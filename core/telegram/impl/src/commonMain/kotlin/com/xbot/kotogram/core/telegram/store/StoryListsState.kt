package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.PagedList
import io.xbot.tdlib.api.Story
import io.xbot.tdlib.api.StoryAlbum
import io.xbot.tdlib.api.StoryList
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

internal class StoryListsState(
    val chatCounts: PersistentMap<StoryList, Int> = persistentMapOf(),
    val activeListCanLoadMore: PersistentMap<StoryList, Boolean> = persistentMapOf(),
    val chatPageStories: PersistentMap<Long, PagedList<Story>> = persistentMapOf(),
    val pinnedStoryIds: PersistentMap<Long, List<Int>> = persistentMapOf(),
    val archivedStories: PersistentMap<Long, PagedList<Story>> = persistentMapOf(),
    val albumStories: PersistentMap<StoryAlbumKey, PagedList<Story>> = persistentMapOf(),
    val albums: PersistentMap<Long, List<StoryAlbum>> = persistentMapOf(),
) {
    @Suppress("LongParameterList")
    fun copy(
        chatCounts: PersistentMap<StoryList, Int> = this.chatCounts,
        activeListCanLoadMore: PersistentMap<StoryList, Boolean> = this.activeListCanLoadMore,
        chatPageStories: PersistentMap<Long, PagedList<Story>> = this.chatPageStories,
        pinnedStoryIds: PersistentMap<Long, List<Int>> = this.pinnedStoryIds,
        archivedStories: PersistentMap<Long, PagedList<Story>> = this.archivedStories,
        albumStories: PersistentMap<StoryAlbumKey, PagedList<Story>> = this.albumStories,
        albums: PersistentMap<Long, List<StoryAlbum>> = this.albums,
    ) = StoryListsState(
        chatCounts,
        activeListCanLoadMore,
        chatPageStories,
        pinnedStoryIds,
        archivedStories,
        albumStories,
        albums,
    )
}
