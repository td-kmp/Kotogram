package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.StoryAlbum
import io.xbot.tdlib.api.UpdateStoryListChatCount

internal val StoryListsReducer = reducer(AccountState::storyLists, { copy(storyLists = it) }) {
    on<UpdateStoryListChatCount> { copy(chatCounts = chatCounts.putting(it.storyList, it.chatCount)) }

    on<StoryListsAction.ActiveListLoaded> {
        copy(activeListCanLoadMore = activeListCanLoadMore.putting(it.storyList, it.canLoadMore))
    }
    on<StoryListsAction.AlbumsLoaded> { copy(albums = albums.putting(it.chatId, it.albums)) }
    on<StoryListsAction.AlbumCreated> { created -> editingAlbums(created.chatId) { it + created.album } }
    on<StoryListsAction.AlbumsReordered> { reordered ->
        editingAlbums(reordered.chatId) { albums ->
            albums.sortedBy { album -> reordered.storyAlbumIds.indexOf(album.id).takeIf { it >= 0 } ?: Int.MAX_VALUE }
        }
    }
    on<StoryListsAction.AlbumDeleted> { deleted ->
        editingAlbums(deleted.chatId) { albums ->
            albums.filter {
                it.id !=
                    deleted.storyAlbumId
            }
        }
    }
    on<StoryListsAction.AlbumRenamed> { replacingAlbum(it.chatId, it.album) }
    on<StoryListsAction.AlbumChanged> { replacingAlbum(it.chatId, it.album) }
}

private fun StoryListsState.replacingAlbum(
    chatId: Long,
    album: StoryAlbum,
): StoryListsState = editingAlbums(chatId) { albums -> albums.map { if (it.id == album.id) album else it } }

private fun StoryListsState.editingAlbums(
    chatId: Long,
    transform: (List<StoryAlbum>) -> List<StoryAlbum>,
): StoryListsState = albums[chatId]?.let { copy(albums = albums.putting(chatId, transform(it))) } ?: this
