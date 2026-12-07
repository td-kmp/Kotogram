package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.StoryAlbum
import io.xbot.tdlib.api.StoryList
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

internal data class StoryListsState(
    val chatCounts: PersistentMap<StoryList, Int> = persistentMapOf(),
    val activeListCanLoadMore: PersistentMap<StoryList, Boolean> = persistentMapOf(),
    val albums: PersistentMap<Long, List<StoryAlbum>> = persistentMapOf(),
) : StoreState()
