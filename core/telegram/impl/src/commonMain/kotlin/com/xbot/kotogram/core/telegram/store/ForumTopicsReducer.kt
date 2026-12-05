package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.extensions.applying
import com.xbot.kotogram.core.telegram.extensions.changedMessageKey
import com.xbot.kotogram.core.telegram.extensions.order
import com.xbot.kotogram.core.telegram.extensions.reordered
import io.xbot.tdlib.api.ForumTopic
import io.xbot.tdlib.api.ForumTopics
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.MessageTopicForum
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateDeleteMessages
import io.xbot.tdlib.api.UpdateForumTopic
import io.xbot.tdlib.api.UpdateForumTopicInfo
import io.xbot.tdlib.api.UpdateNewMessage
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.toPersistentList

// Adapted from TelegramCore's ForumChannels: TDLib keeps no topic list, so pages and updates are merged here.
@Suppress("TooManyFunctions")
internal object ForumTopicsReducer {
    fun reduce(
        state: AccountState,
        update: Update,
    ): AccountState = when (update) {
        is UpdateForumTopicInfo -> state.changingList(update.info.chatId) { list ->
            val id = update.info.forumTopicId
            val topic = list.topics[id]
            if (topic == null) {
                list.copy(staleTopicIds = list.staleTopicIds.adding(id))
            } else {
                list.copy(topics = list.topics.putting(id, topic.copy(info = update.info)))
            }
        }

        is UpdateForumTopic -> state.changingList(update.chatId) { list -> list.applying(update) }

        is UpdateNewMessage -> state.receiving(update.message)

        is UpdateDeleteMessages -> if (update.isPermanent) state.losingLastMessages(update) else state

        else -> state.applyingToLastMessages(update)
    }

    fun withPage(
        state: AccountState,
        chatId: Long,
        offset: ForumTopicsOffset,
        page: ForumTopics,
    ): AccountState {
        val list = state.forumTopics[chatId] ?: ForumTopicList()
        var topics = list.topics
        for (topic in page.topics) {
            val id = topic.info.forumTopicId
            topics = topics.putting(id, topics[id]?.let { merged(stored = it, page = topic) } ?: topic)
        }
        val pagePinned = page.topics.filter { it.isPinned }.map { it.info.forumTopicId }
        val pinned = if (offset == ForumTopicsOffset.First) {
            pagePinned.toPersistentList()
        } else {
            list.pinnedTopicIds.addingAll(pagePinned.filterNot { it in list.pinnedTopicIds })
        }
        val next = page.takeIf { it.topics.isNotEmpty() }?.let {
            ForumTopicsOffset(it.nextOffsetDate, it.nextOffsetMessageId, it.nextOffsetForumTopicId)
        }
        return state.copy(
            forumTopics = state.forumTopics.putting(
                chatId,
                list.copy(topics = topics, pinnedTopicIds = pinned, nextOffset = next),
            ),
        )
    }

    fun withTopic(
        state: AccountState,
        chatId: Long,
        topic: ForumTopic,
    ): AccountState = state.changingList(chatId) { list ->
        val id = topic.info.forumTopicId
        list.copy(
            topics = list.topics.putting(id, topic),
            pinnedTopicIds = list.pinnedTopicIds.pinning(id, topic.isPinned),
            staleTopicIds = list.staleTopicIds.removing(id),
        )
    }

    fun withoutTopic(
        state: AccountState,
        chatId: Long,
        forumTopicId: Int,
    ): AccountState = state.changingList(chatId) { list ->
        list.copy(
            topics = list.topics.removing(forumTopicId),
            pinnedTopicIds = list.pinnedTopicIds.removing(forumTopicId),
            staleTopicIds = list.staleTopicIds.removing(forumTopicId),
        )
    }

    private fun ForumTopicList.applying(update: UpdateForumTopic): ForumTopicList {
        val topic = topics[update.forumTopicId] ?: return this
        val last = topic.lastMessage
        val isPartlyRead = last != null && update.lastReadInboxMessageId in topic.lastReadInboxMessageId + 1..<last.id
        val changed = topic.copy(
            isPinned = update.isPinned,
            lastReadInboxMessageId = update.lastReadInboxMessageId,
            lastReadOutboxMessageId = update.lastReadOutboxMessageId,
            unreadMentionCount = update.unreadMentionCount,
            unreadReactionCount = update.unreadReactionCount,
            unreadPollVoteCount = update.unreadPollVoteCount,
            notificationSettings = update.notificationSettings,
            draftMessage = update.draftMessage,
            unreadCount = if (last == null || update.lastReadInboxMessageId >= last.id) 0 else topic.unreadCount,
        ).reordered()
        return copy(
            topics = topics.putting(update.forumTopicId, changed),
            pinnedTopicIds = pinnedTopicIds.pinning(update.forumTopicId, update.isPinned),
            staleTopicIds = if (isPartlyRead) staleTopicIds.adding(update.forumTopicId) else staleTopicIds,
        )
    }

    private fun AccountState.losingLastMessages(update: UpdateDeleteMessages): AccountState =
        changingList(update.chatId) { list ->
            val lost = list.topics.values
                .filter { topic -> topic.lastMessage?.id?.let { it in update.messageIds } == true }
                .map { it.info.forumTopicId }
            if (lost.isEmpty()) list else list.copy(staleTopicIds = list.staleTopicIds.addingAll(lost))
        }

    private fun AccountState.receiving(message: Message): AccountState {
        val topicId = (message.topicId as? MessageTopicForum)?.forumTopicId ?: return this
        return changingTopic(message.chatId, topicId) { topic ->
            val last = topic.lastMessage
            val latest = if (last == null || message.order() >= last.order()) {
                topic.copy(lastMessage = message).reordered()
            } else {
                topic
            }
            val isUnread = !message.isOutgoing && message.id > topic.lastReadInboxMessageId
            if (isUnread) latest.copy(unreadCount = latest.unreadCount + 1) else latest
        }
    }

    private fun AccountState.applyingToLastMessages(update: Update): AccountState {
        val key = update.changedMessageKey() ?: return this
        return changingList(key.chatId) { list ->
            val changed = list.topics.values.filter { it.lastMessage?.id == key.messageId }
            if (changed.isEmpty()) {
                list
            } else {
                list.copy(
                    topics = changed.fold(list.topics) { topics, topic ->
                        val message = topic.lastMessage?.applying(update)
                        topics.putting(topic.info.forumTopicId, topic.copy(lastMessage = message).reordered())
                    },
                )
            }
        }
    }

    // Adapted from TelegramCore's mergedMessageHistoryThreadData: what this client saw after the page stays.
    private fun merged(
        stored: ForumTopic,
        page: ForumTopic,
    ): ForumTopic {
        val pageLast = page.lastMessage
        val newerLast = stored.lastMessage?.takeIf { pageLast == null || it.order() > pageLast.order() }
        val newerRead = stored.lastReadInboxMessageId > page.lastReadInboxMessageId
        val topic = page.copy(
            lastMessage = newerLast ?: pageLast,
            lastReadInboxMessageId = if (newerRead) stored.lastReadInboxMessageId else page.lastReadInboxMessageId,
            unreadCount = if (newerRead) stored.unreadCount else page.unreadCount,
        )
        return if (newerLast != null) topic.reordered() else topic
    }

    private fun PersistentList<Int>.pinning(
        topicId: Int,
        isPinned: Boolean,
    ) = when {
        isPinned && topicId !in this -> addingAt(0, topicId)
        !isPinned && topicId in this -> removing(topicId)
        else -> this
    }

    private inline fun AccountState.changingList(
        chatId: Long,
        change: (ForumTopicList) -> ForumTopicList,
    ): AccountState {
        val list = forumTopics[chatId] ?: return this
        return copy(forumTopics = forumTopics.putting(chatId, change(list)))
    }

    private inline fun AccountState.changingTopic(
        chatId: Long,
        topicId: Int,
        change: (ForumTopic) -> ForumTopic,
    ): AccountState = changingList(chatId) { list ->
        val topic = list.topics[topicId] ?: return@changingList list
        list.copy(topics = list.topics.putting(topicId, change(topic)))
    }
}
