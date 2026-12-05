package com.xbot.kotogram.core.telegram.messages

import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.network.DefaultSharedWakeupManager
import com.xbot.kotogram.core.telegram.store.AccountStore
import io.xbot.tdlib.api.GetChat
import io.xbot.tdlib.api.GetForumTopic
import io.xbot.tdlib.api.GetMessageThread
import io.xbot.tdlib.api.MessageTopic
import io.xbot.tdlib.api.MessageTopicDirectMessages
import io.xbot.tdlib.api.MessageTopicForum
import io.xbot.tdlib.api.MessageTopicThread
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateDirectMessagesChatTopic
import io.xbot.tdlib.api.UpdateForumTopic
import io.xbot.tdlib.api.UpdateMessageInteractionInfo
import io.xbot.tdlib.api.UpdateNewMessage
import io.xbot.tdlib.api.ViewMessages
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Adapted from TelegramCore's AccountViewTracker history views and installInteractiveReadMessagesAction.
internal class DefaultMessageHistoryRepository(
    private val client: TdClient,
    private val store: AccountStore,
    private val opened: OpenedChats,
    private val wakeupManager: DefaultSharedWakeupManager,
) : MessageHistoryRepository {
    override fun messageHistory(
        chatId: Long,
        topicId: MessageTopic?,
        anchor: MessageHistoryAnchor,
        count: Int,
    ): Flow<MessageHistoryView> = channelFlow {
        val updates = Channel<Update>(Channel.UNLIMITED)
        launch(start = CoroutineStart.UNDISPATCHED) { client.updates.collect { updates.send(it) } }
        val source = MessageHistorySource(client, chatId, topicId)
        opened.open(chatId)
        try {
            val start = startOf(source)
            var read = start.read
            val window = MessageHistoryWindow(source, count)
            send(window.toView(read, isLoading = true))
            window.load(anchor, start.lastReadWhenUnread, start.lastMessageId).onLeft {
                Logger.e { "History of chat $chatId wasn't loaded: $it" }
            }
            send(window.toView(read, isLoading = false))
            val unseen = mutableListOf<Long>()
            merge(
                updates.receiveAsFlow().map(HistoryEvent::Changed),
                chatReadStates(source).map(HistoryEvent::ReadChanged),
                wakeupManager.inForeground.map(HistoryEvent::ForegroundChanged),
            ).collect { event ->
                when (event) {
                    is HistoryEvent.Changed -> {
                        val changed = window.applying(event.update)
                        val following = read.following(event.update, source)
                        if (changed || following != read) {
                            read = following
                            send(window.toView(read, isLoading = false))
                        }
                        val arrived = (event.update as? UpdateNewMessage)?.message
                            ?.takeIf { changed && !it.isOutgoing && window.isAtUpperBound }
                        if (arrived != null) {
                            if (wakeupManager.inForeground.value) view(source, [arrived.id]) else unseen += arrived.id
                        }
                    }

                    is HistoryEvent.ReadChanged -> if (event.read != read) {
                        read = event.read
                        send(window.toView(read, isLoading = false))
                    }

                    is HistoryEvent.ForegroundChanged -> if (event.isInForeground && unseen.isNotEmpty()) {
                        view(source, unseen.toList())
                        unseen.clear()
                    }
                }
            }
        } finally {
            withContext(NonCancellable) { opened.close(chatId) }
        }
    }

    private suspend fun startOf(source: MessageHistorySource): HistoryStart = when (val topic = source.topicId) {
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

    private fun chatReadStates(source: MessageHistorySource): Flow<MessageReadState> = if (source.topicId == null) {
        store.state
            .map { state ->
                val chat = state.peers.chats[source.chatId]
                MessageReadState(chat?.lastReadInboxMessageId ?: 0L, chat?.lastReadOutboxMessageId ?: 0L)
            }
            .distinctUntilChanged()
    } else {
        emptyFlow()
    }

    private fun MessageReadState.following(
        update: Update,
        source: MessageHistorySource,
    ): MessageReadState = when (val topic = source.topicId) {
        is MessageTopicForum -> (update as? UpdateForumTopic)
            ?.takeIf { it.chatId == source.chatId && it.forumTopicId == topic.forumTopicId }
            ?.let { MessageReadState(it.lastReadInboxMessageId, it.lastReadOutboxMessageId) }

        is MessageTopicThread -> (update as? UpdateMessageInteractionInfo)
            ?.takeIf { it.chatId == source.chatId && it.messageId == topic.messageThreadId }
            ?.interactionInfo?.replyInfo
            ?.let { MessageReadState(it.lastReadInboxMessageId, it.lastReadOutboxMessageId) }

        is MessageTopicDirectMessages -> (update as? UpdateDirectMessagesChatTopic)?.topic
            ?.takeIf { it.chatId == source.chatId && it.id == topic.directMessagesChatTopicId }
            ?.let { MessageReadState(it.lastReadInboxMessageId, it.lastReadOutboxMessageId) }

        else -> null
    } ?: this

    private suspend fun view(
        source: MessageHistorySource,
        messageIds: List<Long>,
    ) {
        client.request(ViewMessages(source.chatId, messageIds, source.viewSource, forceRead = false))
    }
}
