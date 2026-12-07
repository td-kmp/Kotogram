package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.ForumTopic
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.PersistentSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf

// Adapted from TelegramCore's ForumChannelTopics: a forum's topics, filled by pages and kept by updates.
internal data class ForumTopicList(
    val topics: PersistentMap<Int, ForumTopic> = persistentMapOf(),
    val pinnedTopicIds: PersistentList<Int> = persistentListOf(),
    val nextOffset: ForumTopicsOffset? = ForumTopicsOffset.First,
    val staleTopicIds: PersistentSet<Int> = persistentSetOf(),
) : StoreState() {
    val topicIds: List<Int> by lazy {
        val pinned = pinnedTopicIds.filter { it in topics }
        pinned + topics.values
            .filter { it.info.forumTopicId !in pinned }
            .sortedWith(compareByDescending<ForumTopic> { it.order }.thenByDescending { it.info.forumTopicId })
            .map { it.info.forumTopicId }
    }
}
