package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.ForumTopic
import io.xbot.tdlib.api.ForumTopics

internal sealed interface ForumTopicsAction : AccountAction {
    data class PageLoaded(
        val chatId: Long,
        val offset: ForumTopicsOffset,
        val page: ForumTopics,
    ) : ForumTopicsAction

    data class TopicLoaded(
        val chatId: Long,
        val topic: ForumTopic,
    ) : ForumTopicsAction

    data class TopicRemoved(
        val chatId: Long,
        val forumTopicId: Int,
    ) : ForumTopicsAction
}
