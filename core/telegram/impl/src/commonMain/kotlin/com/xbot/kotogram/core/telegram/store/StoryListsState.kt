package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Stories
import io.xbot.tdlib.api.Story
import io.xbot.tdlib.api.StoryAlbum
import io.xbot.tdlib.api.StoryList
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

internal data class StoryListsState(
    val chatCounts: PersistentMap<StoryList, Int> = persistentMapOf(),
    val activeListCanLoadMore: PersistentMap<StoryList, Boolean> = persistentMapOf(),
    val albums: PersistentMap<Long, List<StoryAlbum>> = persistentMapOf(),
    val postedToChatPage: PersistentMap<Long, ListSlot<Story, Stories>> = persistentMapOf(),
    val archived: PersistentMap<Long, ListSlot<Story, Stories>> = persistentMapOf(),
    val albumStories: PersistentMap<StoryAlbumKey, ListSlot<Story, Stories>> = persistentMapOf(),
) : StoreState()
