package com.xbot.kotogram.core.telegram.store

internal data class ForumTopicsOffset(
    val date: Int,
    val messageId: Long,
    val forumTopicId: Int,
) {
    companion object {
        val First = ForumTopicsOffset(date = 0, messageId = 0L, forumTopicId = 0)
    }
}
