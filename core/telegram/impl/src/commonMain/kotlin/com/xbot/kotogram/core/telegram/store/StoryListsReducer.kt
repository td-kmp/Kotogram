@file:Suppress("TooManyFunctions")

package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.LoadedList
import com.xbot.kotogram.core.telegram.extensions.editing
import com.xbot.kotogram.core.telegram.extensions.editingFirstPage
import com.xbot.kotogram.core.telegram.extensions.editingList
import com.xbot.kotogram.core.telegram.extensions.placing
import com.xbot.kotogram.core.telegram.extensions.reloading
import com.xbot.kotogram.core.telegram.extensions.removingLoaded
import com.xbot.kotogram.core.telegram.extensions.replacing
import io.xbot.tdlib.api.Stories
import io.xbot.tdlib.api.Story
import io.xbot.tdlib.api.StoryAlbum
import io.xbot.tdlib.api.StoryList
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateStory
import io.xbot.tdlib.api.UpdateStoryDeleted
import io.xbot.tdlib.api.UpdateStoryListChatCount
import io.xbot.tdlib.api.UpdateStoryPostSucceeded

internal fun AccountState.reduceStoryLists(update: Update): AccountState {
    val reduced = storyLists.reduce(update)
    return if (reduced === storyLists) this else copy(storyLists = reduced)
}

private fun StoryListsState.reduce(update: Update): StoryListsState = when (update) {
    is UpdateStoryListChatCount -> update.let { copy(chatCounts = chatCounts.putting(it.storyList, it.chatCount)) }
    is UpdateStory -> update.let { placingStory(it.story) }
    is UpdateStoryPostSucceeded -> update.let { placingStory(it.story) }
    is UpdateStoryDeleted -> update.let { withoutStory(it.storyPosterChatId, it.storyId) }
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

internal fun StoryListsState.withStoryAlbums(
    chatId: Long,
    albums: List<StoryAlbum>,
): StoryListsState = copy(albums = this.albums.putting(chatId, albums))

internal fun StoryListsState.addingStoryAlbum(
    chatId: Long,
    album: StoryAlbum,
): StoryListsState = editingAlbums(chatId) { it + album }

internal fun StoryListsState.reorderingStoryAlbums(
    chatId: Long,
    storyAlbumIds: List<Int>,
): StoryListsState = editingAlbums(chatId) { albums ->
    albums.sortedBy { album -> storyAlbumIds.indexOf(album.id).takeIf { it >= 0 } ?: Int.MAX_VALUE }
}

internal fun StoryListsState.deletingStoryAlbum(
    chatId: Long,
    storyAlbumId: Int,
): StoryListsState = editingAlbums(chatId) { albums ->
    albums.filter {
        it.id !=
            storyAlbumId
    }
}

internal fun StoryListsState.renamingStoryAlbum(
    chatId: Long,
    album: StoryAlbum,
): StoryListsState = replacingAlbum(chatId, album)

internal fun StoryListsState.changingStoryAlbum(
    chatId: Long,
    album: StoryAlbum,
): StoryListsState = replacingAlbum(chatId, album).reloadingAlbumStories(chatId, album.id)

internal fun StoryListsState.withActiveListLoaded(
    storyList: StoryList,
    canLoadMore: Boolean,
): StoryListsState = copy(activeListCanLoadMore = activeListCanLoadMore.putting(storyList, canLoadMore))

// Adapted from TelegramCore's PeerStoryListContext: a story joins or leaves by where it's posted, in the list's order.
internal fun StoryListsState.placingStory(story: Story): StoryListsState {
    if (story.isBeingPosted) return this
    val chatId = story.posterChatId
    val posted = postedToChatPage[chatId]?.let { slot ->
        if (story.isPostedToChatPage) {
            slot.editingList { placing(story, slot.firstPage?.pinnedStoryIds.orEmpty()) }
        } else {
            slot.editingList { removingLoaded { it.id == story.id } }.editingFirstPage { unpinning(story.id) }
        }
    }
    val archive = archived[chatId]?.editingList { placing(story, []) }
    // Adapted from TelegramCore's PeerStoryListContext: an album asks its stories again when one joins or leaves it.
    val albums = albumStories.editing { key, slot ->
        val belongs = key.storyAlbumId in story.albumIds
        val isLoaded = slot.list.items.any { it.id == story.id }
        when {
            key.chatId != chatId -> slot
            isLoaded && belongs -> slot.editingList { replacing({ it.id == story.id }) { story } }
            isLoaded || belongs -> slot.reloading()
            else -> slot
        }
    }
    return copy(
        postedToChatPage = posted?.let { postedToChatPage.putting(chatId, it) } ?: postedToChatPage,
        archived = archive?.let { archived.putting(chatId, it) } ?: archived,
        albumStories = albums,
    )
}

internal fun StoryListsState.withoutStory(
    chatId: Long,
    storyId: Int,
): StoryListsState {
    val posted = postedToChatPage[chatId]
        ?.editingList { removingLoaded { it.id == storyId } }
        ?.editingFirstPage { unpinning(storyId) }
    val archive = archived[chatId]?.editingList { removingLoaded { it.id == storyId } }
    val albums = albumStories.editing { key, slot ->
        if (key.chatId == chatId) slot.editingList { removingLoaded { it.id == storyId } } else slot
    }
    return copy(
        postedToChatPage = posted?.let { postedToChatPage.putting(chatId, it) } ?: postedToChatPage,
        archived = archive?.let { archived.putting(chatId, it) } ?: archived,
        albumStories = albums,
    )
}

internal fun StoryListsState.pinningStories(
    chatId: Long,
    storyIds: List<Int>,
): StoryListsState {
    val slot = postedToChatPage[chatId] ?: return this
    val pinned = slot
        .editingList { copy(items = items.sortedWith(storyOrder(storyIds))) }
        .editingFirstPage { copy(pinnedStoryIds = storyIds) }
    return copy(postedToChatPage = postedToChatPage.putting(chatId, pinned))
}

internal fun StoryListsState.reloadingAlbumStories(
    chatId: Long,
    storyAlbumId: Int,
): StoryListsState {
    val key = albumStories.keys.firstOrNull { it.chatId == chatId && it.storyAlbumId == storyAlbumId } ?: return this
    return copy(albumStories = albumStories.putting(key, albumStories.getValue(key).reloading()))
}

private fun LoadedList<Story>.placing(
    story: Story,
    pinnedStoryIds: List<Int>,
): LoadedList<Story> {
    val order = storyOrder(pinnedStoryIds)
    return placing(story, isSame = { it.id == story.id }, precedes = { order.compare(story, it) < 0 })
}

// Adapted from TelegramCore's PeerStoryListContext: the pinned stories first, in their order, then the newest.
private fun storyOrder(pinnedStoryIds: List<Int>): Comparator<Story> =
    compareBy<Story> { story -> pinnedStoryIds.indexOf(story.id).takeIf { it >= 0 } ?: Int.MAX_VALUE }
        .thenByDescending { it.date }

private fun Stories.unpinning(storyId: Int): Stories =
    if (storyId in pinnedStoryIds) copy(pinnedStoryIds = pinnedStoryIds - storyId) else this
