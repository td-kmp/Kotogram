package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import arrow.core.raise.either
import arrow.core.right
import com.xbot.kotogram.core.telegram.LoadedList
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.applying
import com.xbot.kotogram.core.telegram.extensions.changedMessageKey
import com.xbot.kotogram.core.telegram.extensions.isMessageChange
import com.xbot.kotogram.core.telegram.extensions.removingLoaded
import com.xbot.kotogram.core.telegram.extensions.replacing
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.updatesOf
import com.xbot.kotogram.core.telegram.extensions.view
import com.xbot.kotogram.core.telegram.store.AccountClient
import io.xbot.tdlib.api.GetChat
import io.xbot.tdlib.api.GetForumTopic
import io.xbot.tdlib.api.GetMessageThread
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.MessageTopicDirectMessages
import io.xbot.tdlib.api.MessageTopicForum
import io.xbot.tdlib.api.MessageTopicThread
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateDeleteMessages
import io.xbot.tdlib.api.UpdateDirectMessagesChatTopic
import io.xbot.tdlib.api.UpdateForumTopic
import io.xbot.tdlib.api.UpdateMessageInteractionInfo
import io.xbot.tdlib.api.UpdateNewMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Adapted from Postbox's MutableMessageHistoryView: a history opened at an anchor, kept current until it is closed.
@Suppress("TooManyFunctions")
internal class DefaultMessageHistoryContext(
    private val store: AccountClient.Store,
    private val client: AccountClient,
    parent: CoroutineScope,
    opened: OpenedChats,
    private val source: MessageHistorySource,
    private val anchor: MessageHistoryAnchor,
    private val count: Int,
) : MessageHistoryContext {
    private val scope = CoroutineScope(parent.coroutineContext + SupervisorJob(parent.coroutineContext[Job]))
    private var openingLastMessageId: Long? = null

    override val messages: StateFlow<LoadedList<Message>>
        field = MutableStateFlow(LoadedList(isLoading = true))

    override val anchorMessageId: StateFlow<Long?>
        field = MutableStateFlow(null)

    override val readState: StateFlow<MessageReadState>
        field = MutableStateFlow(MessageReadState())

    override val hasEarlier: StateFlow<Boolean>
        field = MutableStateFlow(false)

    override val hasLater: StateFlow<Boolean>
        field = MutableStateFlow(false)

    init {
        scope.launch(start = CoroutineStart.UNDISPATCHED) { opened.whileOpen(source.chatId) { awaitCancellation() } }
        // Workaround: collectors of updatesOf aren't ordered against each other, so one collector takes all.
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            client.updates
                .filter { it is UpdateNewMessage || it is UpdateDeleteMessages || it.isMessageChange }
                .collect(::following)
        }
        scope.launch(start = CoroutineStart.UNDISPATCHED) { followReadState() }
        scope.launch { loading(HistoryCursor.Opening) }
    }

    override suspend fun loadEarlier(): Either<TelegramError, Unit> {
        val oldest = messages.value.items.lastOrNull()?.takeIf { hasEarlier.value } ?: return Unit.right()
        return loading(HistoryCursor.Before(oldest.id))
    }

    override suspend fun loadLater(): Either<TelegramError, Unit> {
        val newest = messages.value.items.firstOrNull()?.takeIf { hasLater.value } ?: return Unit.right()
        return loading(HistoryCursor.After(newest.id))
    }

    override fun close() = scope.cancel()

    private suspend fun loading(cursor: HistoryCursor): Either<TelegramError, Unit> {
        if (cursor != HistoryCursor.Opening && !claim()) return Unit.right()
        var page: Either<TelegramError, HistoryPage>? = null
        try {
            return load(cursor).also { page = it }.map { }
        } finally {
            settle(cursor, page)
        }
    }

    private fun claim(): Boolean {
        while (true) {
            val current = messages.value
            if (current.isLoading) return false
            if (messages.compareAndSet(current, current.copy(isLoading = true, error = null))) return true
        }
    }

    private fun settle(
        cursor: HistoryCursor,
        page: Either<TelegramError, HistoryPage>?,
    ) {
        val loaded = page?.getOrNull()
        when (cursor) {
            HistoryCursor.Opening -> loaded?.let {
                hasEarlier.value = it.hasEarlier
                hasLater.value = it.hasLater
            }

            is HistoryCursor.Before -> loaded?.let { hasEarlier.value = it.hasEarlier }

            is HistoryCursor.After -> loaded?.let { hasLater.value = it.hasLater }
        }
        messages.update { current ->
            when {
                page == null -> current.copy(isLoading = false)

                loaded == null -> current.copy(isLoading = false, error = page.leftOrNull())

                else -> {
                    val opensAwayFromNewest = cursor == HistoryCursor.Opening && loaded.hasLater
                    val arrived = if (opensAwayFromNewest) [] else current.items
                    LoadedList(merged(arrived, loaded.messages), isComplete = !hasEarlier.value && !hasLater.value)
                }
            }
        }
    }

    private fun following(update: Update) = messages.update { current ->
        when (update) {
            is UpdateNewMessage -> current.arriving(update.message)

            is UpdateDeleteMessages ->
                if (update.chatId == source.chatId) current.removingLoaded { it.id in update.messageIds } else current

            else -> current.changing(update)
        }
    }

    private fun LoadedList<Message>.arriving(message: Message): LoadedList<Message> = when {
        !source.contains(message) -> this
        items.any { it.id == message.id } -> replacing({ it.id == message.id }) { message }
        hasLater.value -> this
        else -> copy(items = merged(items, [message]))
    }

    private fun LoadedList<Message>.changing(update: Update): LoadedList<Message> {
        val key = update.changedMessageKey()?.takeIf { it.chatId == source.chatId }
        val message = key?.let { items.firstOrNull { it.id == key.messageId } } ?: return this
        val changed = message.applying(update)
        return when {
            changed === message -> this
            changed.id == message.id -> replacing({ it.id == message.id }) { changed }
            else -> copy(items = merged(items.filter { it.id != message.id }, [changed]))
        }
    }

    private suspend fun followReadState() {
        when (val topic = source.topicId) {
            null -> store.view { it.peers.chats[source.chatId] }
                .filterNotNull()
                .collect { readState.value = MessageReadState(it.lastReadInboxMessageId, it.lastReadOutboxMessageId) }

            is MessageTopicForum -> client.updatesOf<UpdateForumTopic>()
                .filter { it.chatId == source.chatId && it.forumTopicId == topic.forumTopicId }
                .collect { readState.value = MessageReadState(it.lastReadInboxMessageId, it.lastReadOutboxMessageId) }

            is MessageTopicThread -> client.updatesOf<UpdateMessageInteractionInfo>()
                .filter { it.chatId == source.chatId && it.messageId == topic.messageThreadId }
                .mapNotNull { it.interactionInfo?.replyInfo }
                .collect { readState.value = MessageReadState(it.lastReadInboxMessageId, it.lastReadOutboxMessageId) }

            is MessageTopicDirectMessages -> client.updatesOf<UpdateDirectMessagesChatTopic>()
                .map { it.topic }
                .filter { it.chatId == source.chatId && it.id == topic.directMessagesChatTopicId }
                .collect { readState.value = MessageReadState(it.lastReadInboxMessageId, it.lastReadOutboxMessageId) }

            else -> Unit
        }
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

    private fun merged(
        messages: List<Message>,
        more: List<Message>,
    ): List<Message> = (more + messages).distinctBy { it.id }.sortedByDescending { it.id }

    private companion object {
        const val MAX_PAGES = 8
    }
}
