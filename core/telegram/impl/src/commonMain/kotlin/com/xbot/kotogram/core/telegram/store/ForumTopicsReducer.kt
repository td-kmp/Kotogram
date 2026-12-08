@file:Suppress("TooManyFunctions")

package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.extensions.applying
import com.xbot.kotogram.core.telegram.extensions.changedMessageKey
import com.xbot.kotogram.core.telegram.extensions.isMessageChange
import com.xbot.kotogram.core.telegram.extensions.order
import com.xbot.kotogram.core.telegram.extensions.reordered
import com.xbot.kotogram.core.telegram.store.ForumTopicsAction.PageLoaded
import com.xbot.kotogram.core.telegram.store.ForumTopicsAction.TopicLoaded
import com.xbot.kotogram.core.telegram.store.ForumTopicsAction.TopicRemoved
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
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.toPersistentList

// Adapted from TelegramCore's ForumChannels: TDLib keeps no topic list, so pages and updates are merged here.
internal fun AccountState.reduceForumTopics(action: Any): AccountState {
    val reduced = forumTopics.reduce(action)
    return if (reduced === forumTopics) this else copy(forumTopics = reduced)
}

private fun PersistentMap<Long, ForumTopicList>.reduce(action: Any): PersistentMap<Long, ForumTopicList> =
    when (action) {
        is UpdateForumTopicInfo -> action.let { update ->
            changingList(update.info.chatId) { list ->
                val id = update.info.forumTopicId
                val topic = list.topics[id]
                if (topic == null) {
                    list.copy(staleTopicIds = list.staleTopicIds.adding(id))
                } else {
                    list.copy(topics = list.topics.putting(id, topic.copy(info = update.info)))
                }
            }
        }

        is UpdateForumTopic -> action.let { update -> changingList(update.chatId) { it.applying(update) } }

        is UpdateNewMessage -> action.let { receiving(it.message) }

        is UpdateDeleteMessages -> action.let { if (it.isPermanent) losingLastMessages(it) else this }

        is Update if action.isMessageChange -> action.let { applyingToLastMessages(it) }

        is PageLoaded -> action.let { withPage(it.chatId, it.offset, it.page) }

        is TopicLoaded -> action.let { withTopic(it.chatId, it.topic) }

        is TopicRemoved -> action.let { withoutTopic(it.chatId, it.forumTopicId) }

        else -> this
    }

private fun PersistentMap<Long, ForumTopicList>.withPage(
    chatId: Long,
    offset: ForumTopicsOffset,
    page: ForumTopics,
): PersistentMap<Long, ForumTopicList> {
    val list = this[chatId] ?: ForumTopicList()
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
    return putting(chatId, list.copy(topics = topics, pinnedTopicIds = pinned, nextOffset = next))
}

private fun PersistentMap<Long, ForumTopicList>.withTopic(
    chatId: Long,
    topic: ForumTopic,
): PersistentMap<Long, ForumTopicList> = changingList(chatId) { list ->
    val id = topic.info.forumTopicId
    list.copy(
        topics = list.topics.putting(id, topic),
        pinnedTopicIds = list.pinnedTopicIds.pinning(id, topic.isPinned),
        staleTopicIds = list.staleTopicIds.removing(id),
    )
}

private fun PersistentMap<Long, ForumTopicList>.withoutTopic(
    chatId: Long,
    forumTopicId: Int,
): PersistentMap<Long, ForumTopicList> = changingList(chatId) { list ->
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

private fun PersistentMap<Long, ForumTopicList>.losingLastMessages(
    update: UpdateDeleteMessages,
): PersistentMap<Long, ForumTopicList> = changingList(update.chatId) { list ->
    val lost = list.topics.values
        .filter { topic -> topic.lastMessage?.id?.let { it in update.messageIds } == true }
        .map { it.info.forumTopicId }
    if (lost.isEmpty()) list else list.copy(staleTopicIds = list.staleTopicIds.addingAll(lost))
}

// Adapted from TelegramCore's message namespaces: a scheduled message isn't part of a topic's history.
private fun PersistentMap<Long, ForumTopicList>.receiving(message: Message): PersistentMap<Long, ForumTopicList> {
    val topicId = (message.topicId as? MessageTopicForum)?.forumTopicId
    if (topicId == null || message.schedulingState != null) return this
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

private fun PersistentMap<Long, ForumTopicList>.applyingToLastMessages(
    update: Update,
): PersistentMap<Long, ForumTopicList> {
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

private inline fun PersistentMap<Long, ForumTopicList>.changingList(
    chatId: Long,
    change: (ForumTopicList) -> ForumTopicList,
): PersistentMap<Long, ForumTopicList> {
    val list = this[chatId] ?: return this
    val changed = change(list)
    return if (changed === list) this else putting(chatId, changed)
}

private inline fun PersistentMap<Long, ForumTopicList>.changingTopic(
    chatId: Long,
    topicId: Int,
    change: (ForumTopic) -> ForumTopic,
): PersistentMap<Long, ForumTopicList> = changingList(chatId) { list ->
    val topic = list.topics[topicId] ?: return@changingList list
    val changed = change(topic)
    if (changed === topic) list else list.copy(topics = list.topics.putting(topicId, changed))
}
