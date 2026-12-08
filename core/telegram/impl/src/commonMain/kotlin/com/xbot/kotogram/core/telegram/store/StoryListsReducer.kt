package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.extensions.placingStory
import com.xbot.kotogram.core.telegram.extensions.reloadingAlbumStories
import com.xbot.kotogram.core.telegram.extensions.withoutStory
import io.xbot.tdlib.api.StoryAlbum
import io.xbot.tdlib.api.UpdateStory
import io.xbot.tdlib.api.UpdateStoryDeleted
import io.xbot.tdlib.api.UpdateStoryListChatCount
import io.xbot.tdlib.api.UpdateStoryPostSucceeded

internal fun AccountState.reduceStoryLists(action: Any): AccountState {
    val reduced = storyLists.reduce(action)
    return if (reduced === storyLists) this else copy(storyLists = reduced)
}

private fun StoryListsState.reduce(action: Any): StoryListsState = when (action) {
    is UpdateStoryListChatCount -> action.let { copy(chatCounts = chatCounts.putting(it.storyList, it.chatCount)) }

    is StoryListsAction.ActiveListLoaded -> action.let {
        copy(activeListCanLoadMore = activeListCanLoadMore.putting(it.storyList, it.canLoadMore))
    }

    is StoryListsAction.AlbumsLoaded -> action.let { copy(albums = albums.putting(it.chatId, it.albums)) }

    is StoryListsAction.AlbumCreated -> action.let { created -> editingAlbums(created.chatId) { it + created.album } }

    is StoryListsAction.AlbumsReordered -> action.let { reordered ->
        editingAlbums(reordered.chatId) { albums ->
            albums.sortedBy { album -> reordered.storyAlbumIds.indexOf(album.id).takeIf { it >= 0 } ?: Int.MAX_VALUE }
        }
    }

    is StoryListsAction.AlbumDeleted -> action.let { deleted ->
        editingAlbums(deleted.chatId) { albums ->
            albums.filter {
                it.id !=
                    deleted.storyAlbumId
            }
        }
    }

    is StoryListsAction.AlbumRenamed -> action.let { replacingAlbum(it.chatId, it.album) }

    is StoryListsAction.AlbumChanged -> action.let { changed ->
        replacingAlbum(changed.chatId, changed.album).reloadingAlbumStories(changed.chatId, changed.album.id)
    }

    is UpdateStory -> action.let { placingStory(it.story) }

    is UpdateStoryPostSucceeded -> action.let { placingStory(it.story) }

    is UpdateStoryDeleted -> action.let { withoutStory(it.storyPosterChatId, it.storyId) }

    else -> this
}

private fun StoryListsState.replacingAlbum(
    chatId: Long,
    album: StoryAlbum,
): StoryListsState = editingAlbums(chatId) { albums -> albums.map { if (it.id == album.id) album else it } }

private fun StoryListsState.editingAlbums(
    chatId: Long,
    transform: (List<StoryAlbum>) -> List<StoryAlbum>,
): StoryListsState = albums[chatId]?.let { copy(albums = albums.putting(chatId, transform(it))) } ?: this
