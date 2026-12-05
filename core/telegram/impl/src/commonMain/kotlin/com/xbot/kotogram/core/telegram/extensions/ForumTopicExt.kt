package com.xbot.kotogram.core.telegram.extensions

import io.xbot.tdlib.api.ForumTopic

// Copied from TDLib's ForumTopic::get_forum_topic_order: the later of the last message and the draft.
internal fun ForumTopic.reordered(): ForumTopic {
    val messageOrder = lastMessage?.order() ?: 0L
    val draftOrder = draftMessage?.let { it.date.toLong() shl Int.SIZE_BITS } ?: 0L
    return copy(order = maxOf(messageOrder, draftOrder))
}

internal fun ForumTopic.isUnread(): Boolean =
    unreadCount > 0 || (lastMessage?.let { !it.isOutgoing && it.id > lastReadInboxMessageId } ?: false)
