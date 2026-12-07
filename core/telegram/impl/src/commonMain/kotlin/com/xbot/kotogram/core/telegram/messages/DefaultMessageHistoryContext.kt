package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import arrow.core.raise.either
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorInsertPosition.Head
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Batch
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Inserted
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Removed
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Updated
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.applying
import com.xbot.kotogram.core.telegram.extensions.changedMessageKey
import com.xbot.kotogram.core.telegram.extensions.onMessageChange
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.paging.CursorPagedContext
import com.xbot.kotogram.core.telegram.paging.PagedContextEvents
import com.xbot.kotogram.core.telegram.paging.PagedContextSpec
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.StoreChange
import io.xbot.tdlib.api.GetChat
import io.xbot.tdlib.api.GetForumTopic
import io.xbot.tdlib.api.GetMessageThread
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.MessageTopicDirectMessages
import io.xbot.tdlib.api.MessageTopicForum
import io.xbot.tdlib.api.MessageTopicThread
import io.xbot.tdlib.api.UpdateDeleteMessages
import io.xbot.tdlib.api.UpdateDirectMessagesChatTopic
import io.xbot.tdlib.api.UpdateForumTopic
import io.xbot.tdlib.api.UpdateMessageInteractionInfo
import io.xbot.tdlib.api.UpdateNewMessage
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Adapted from Postbox's MutableMessageHistoryView: a history opened at an anchor, kept current until it is closed.
@Suppress("TooManyFunctions")
internal class DefaultMessageHistoryContext(
    private val store: AccountStore,
    private val client: TdClient,
    parent: CoroutineScope,
    opened: OpenedChats,
    private val source: MessageHistorySource,
    private val anchor: MessageHistoryAnchor,
    private val count: Int,
) : MessageHistoryContext {
    private val scope = CoroutineScope(parent.coroutineContext + SupervisorJob(parent.coroutineContext[Job]))

    private var openingLastMessageId: Long? = null

    override val anchorMessageId: StateFlow<Long?>
        field = MutableStateFlow(null)

    override val readState: StateFlow<MessageReadState>
        field = MutableStateFlow(MessageReadState())

    private val paged = CursorPagedContext(
        store = store,
        parent = scope,
        spec = PagedContextSpec(
            first = HistoryCursor.Opening,
            load = { cursor, _ -> load(cursor) },
            items = HistoryPage::messages,
            next = { page, _ ->
                page.messages.lastOrNull()?.takeIf { page.hasEarlier }?.let { HistoryCursor.Before(it.id) }
            },
            previous = { page, _ ->
                page.messages.firstOrNull()?.takeIf { page.hasLater }?.let { HistoryCursor.After(it.id) }
            },
            identity = Message::id,
            totalCount = { null },
            events = PagedContextEvents<Message, HistoryPage, Long>().apply { following() },
        ),
    )

    override val state = paged.state

    override val hasEarlier = paged.hasNext

    override val hasLater = paged.hasPrevious

    init {
        scope.launch(start = CoroutineStart.UNDISPATCHED) { opened.whileOpen(source.chatId) { awaitCancellation() } }
        scope.launch { store.changes.collect { change -> readState.update { it.following(change) } } }
    }

    override suspend fun loadEarlier() = paged.loadMore()

    override suspend fun loadLater() = paged.loadPrevious()

    override fun close() {
        paged.close()
        scope.cancel()
    }

    private suspend fun load(cursor: HistoryCursor): Either<TelegramError, HistoryPage> = either {
        when (cursor) {
            HistoryCursor.Opening -> opening().bind()

            is HistoryCursor.Before -> {
                val earlier = earlier(cursor.messageId, [], want = count).bind()
                HistoryPage(earlier.messages, hasEarlier = earlier.hasEarlier, hasLater = true)
            }

            is HistoryCursor.After -> {
                val later = later(cursor.messageId, [], want = count).bind()
                HistoryPage(later.messages, hasEarlier = true, hasLater = later.hasLater)
            }
        }
    }

    // Adapted from Postbox's MutableMessageHistoryView: half the window later than the anchor, the rest at it and earlier.
    private suspend fun opening(): Either<TelegramError, HistoryPage> = either {
        val start = startOf()
        readState.value = start.read
        openingLastMessageId = start.lastMessageId
        val around = when (anchor) {
            MessageHistoryAnchor.UpperBound -> null
            MessageHistoryAnchor.Unread -> start.lastReadWhenUnread
            is MessageHistoryAnchor.Message -> anchor.messageId
        }
        anchorMessageId.value = around
        if (around == null) {
            val latest = source.latest(count).bind()
            val oldest = latest.lastOrNull() ?: return@either HistoryPage([], hasEarlier = false, hasLater = false)
            earlier(oldest.id, latest, want = count).bind().copy(hasLater = false)
        } else {
            val later = later(around, source.around(around, later = count / 2, limit = count).bind(), count / 2).bind()
            val oldest = later.messages.lastOrNull()?.id ?: around
            earlier(oldest, later.messages, want = count).bind().copy(hasLater = later.hasLater)
        }
    }

    // Adapted from Postbox's MutableMessageHistoryView: TDLib's short pages are asked again until the window is full.
    private suspend fun earlier(
        from: Long,
        have: List<Message>,
        want: Int,
    ): Either<TelegramError, HistoryPage> = either {
        var messages = have
        var hasEarlier = true
        var pages = 0
        while (hasEarlier && messages.size < want && pages++ < MAX_PAGES) {
            val older = source.earlierThan(messages.lastOrNull()?.id ?: from, limit = want - messages.size).bind()
            if (older.isEmpty()) hasEarlier = false else messages = merged(messages, older)
        }
        HistoryPage(messages, hasEarlier = hasEarlier, hasLater = true)
    }

    private suspend fun later(
        from: Long,
        have: List<Message>,
        want: Int,
    ): Either<TelegramError, HistoryPage> = either {
        var messages = have
        var hasLater = true
        var pages = 0
        while (hasLater && messages.count { it.id > from } < want && pages++ < MAX_PAGES) {
            val newest = maxOf(messages.firstOrNull()?.id ?: from, from)
            val newer = source.laterThan(newest, limit = want - messages.count { it.id > from }).bind()
            if (newer.isEmpty()) hasLater = false else messages = merged(messages, newer)
        }
        val last = lastMessageId()
        val isAtLast = last != null && messages.any { it.id >= last }
        HistoryPage(messages, hasEarlier = true, hasLater = hasLater && !isAtLast)
    }

    private fun PagedContextEvents<Message, HistoryPage, Long>.following() {
        on<UpdateNewMessage> { update ->
            val message = update.message
            when {
                !source.contains(message) -> null
                message.id in this -> Updated(message)
                hasLater.value -> null
                else -> Inserted(message, Head)
            }
        }
        on<UpdateDeleteMessages> { update ->
            val removed = update.messageIds.filter { update.chatId == source.chatId && it in this }
            if (removed.isEmpty()) null else Batch(removed.map(::Removed))
        }
        onMessageChange { update ->
            val key = update.changedMessageKey()?.takeIf { it.chatId == source.chatId }
            val message = key?.let { this[it.messageId] }
            val changed = message?.applying(update)
            when {
                message == null || changed == null -> null
                changed.id == message.id -> Updated(changed)
                else -> arranging((items - message + changed).sortedByDescending { it.id })
            }
        }
    }

    private fun lastMessageId(): Long? = when (source.topicId) {
        null -> store.state.value.peers.chats[source.chatId]?.lastMessage?.id
        else -> openingLastMessageId
    }

    private suspend fun startOf(): HistoryStart = when (val topic = source.topicId) {
        null -> {
            val chat = store.state.value.peers.chats[source.chatId]
                ?: client.request(GetChat(chatId = source.chatId)).getOrNull()
            HistoryStart(
                read = MessageReadState(chat?.lastReadInboxMessageId ?: 0L, chat?.lastReadOutboxMessageId ?: 0L),
                lastReadWhenUnread = chat?.takeIf { it.unreadCount > 0 }?.lastReadInboxMessageId,
                lastMessageId = chat?.lastMessage?.id,
            )
        }

        is MessageTopicForum -> {
            val forumTopic = client.request(GetForumTopic(source.chatId, topic.forumTopicId)).getOrNull()
            HistoryStart(
                read = MessageReadState(
                    forumTopic?.lastReadInboxMessageId ?: 0L,
                    forumTopic?.lastReadOutboxMessageId ?: 0L,
                ),
                lastReadWhenUnread = forumTopic?.takeIf { it.unreadCount > 0 }?.lastReadInboxMessageId,
                lastMessageId = forumTopic?.lastMessage?.id,
            )
        }

        is MessageTopicThread -> {
            val thread = client.request(GetMessageThread(source.chatId, topic.messageThreadId)).getOrNull()
            val replies = thread?.replyInfo
            HistoryStart(
                read = MessageReadState(replies?.lastReadInboxMessageId ?: 0L, replies?.lastReadOutboxMessageId ?: 0L),
                lastReadWhenUnread = thread?.takeIf { it.unreadMessageCount > 0 }?.replyInfo?.lastReadInboxMessageId,
                lastMessageId = replies?.lastMessageId,
            )
        }

        else -> HistoryStart(read = MessageReadState(), lastReadWhenUnread = null, lastMessageId = null)
    }

    private fun MessageReadState.following(change: StoreChange): MessageReadState = when (val topic = source.topicId) {
        null -> change.after.peers.chats[source.chatId]
            ?.let { MessageReadState(it.lastReadInboxMessageId, it.lastReadOutboxMessageId) }

        is MessageTopicForum -> (change.action as? UpdateForumTopic)
            ?.takeIf { it.chatId == source.chatId && it.forumTopicId == topic.forumTopicId }
            ?.let { MessageReadState(it.lastReadInboxMessageId, it.lastReadOutboxMessageId) }

        is MessageTopicThread -> (change.action as? UpdateMessageInteractionInfo)
            ?.takeIf { it.chatId == source.chatId && it.messageId == topic.messageThreadId }
            ?.interactionInfo?.replyInfo
            ?.let { MessageReadState(it.lastReadInboxMessageId, it.lastReadOutboxMessageId) }

        is MessageTopicDirectMessages -> (change.action as? UpdateDirectMessagesChatTopic)?.topic
            ?.takeIf { it.chatId == source.chatId && it.id == topic.directMessagesChatTopicId }
            ?.let { MessageReadState(it.lastReadInboxMessageId, it.lastReadOutboxMessageId) }

        else -> null
    } ?: this

    private fun merged(
        messages: List<Message>,
        more: List<Message>,
    ): List<Message> = (more + messages).distinctBy { it.id }.sortedByDescending { it.id }

    private companion object {
        const val MAX_PAGES = 8
    }
}
