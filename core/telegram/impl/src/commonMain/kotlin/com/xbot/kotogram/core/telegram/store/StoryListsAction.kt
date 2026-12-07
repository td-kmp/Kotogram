package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.StoryAlbum
import io.xbot.tdlib.api.StoryList

internal sealed interface StoryListsAction : AccountAction {
    data class Pinned(
        val chatId: Long,
        val storyIds: List<Int>,
    ) : StoryListsAction

    data class ActiveListLoaded(
        val storyList: StoryList,
        val canLoadMore: Boolean,
    ) : StoryListsAction

    data class AlbumsLoaded(
        val chatId: Long,
        val albums: List<StoryAlbum>,
    ) : StoryListsAction

    data class AlbumCreated(
        val chatId: Long,
        val album: StoryAlbum,
    ) : StoryListsAction

    data class AlbumsReordered(
        val chatId: Long,
        val storyAlbumIds: List<Int>,
    ) : StoryListsAction

    data class AlbumDeleted(
        val chatId: Long,
        val storyAlbumId: Int,
    ) : StoryListsAction

    data class AlbumRenamed(
        val chatId: Long,
        val album: StoryAlbum,
    ) : StoryListsAction

    data class AlbumChanged(
        val chatId: Long,
        val album: StoryAlbum,
    ) : StoryListsAction
}
