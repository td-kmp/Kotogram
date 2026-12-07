package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.PagedList
import com.xbot.kotogram.core.telegram.extensions.removing
import com.xbot.kotogram.core.telegram.extensions.replacing
import io.xbot.tdlib.api.Story
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateStory
import io.xbot.tdlib.api.UpdateStoryDeleted
import io.xbot.tdlib.api.UpdateStoryListChatCount
import io.xbot.tdlib.api.UpdateStoryPostSucceeded
import kotlinx.collections.immutable.PersistentMap

// Adapted from TelegramCore's PeerStoryListContext: a changed story joins, stays in or leaves each list it belongs to.
internal object StoryListsReducer : SliceReducer<StoryListsState>(
    AccountState::storyLists,
    { state, storyLists -> state.copy(storyLists = storyLists) },
) {
    override fun reduce(
        slice: StoryListsState,
        update: Update,
    ): StoryListsState = when (update) {
        is UpdateStory -> if (update.story.isBeingPosted) slice else slice.applying(update.story)

        is UpdateStoryPostSucceeded -> slice.applying(update.story)

        is UpdateStoryDeleted -> slice.deleting(update.storyPosterChatId, update.storyId)

        is UpdateStoryListChatCount -> slice.copy(
            chatCounts = slice.chatCounts.putting(update.storyList, update.chatCount),
        )

        else -> slice
    }

    fun withPinnedStories(
        state: AccountState,
        chatId: Long,
        storyIds: List<Int>,
    ): AccountState {
        val lists = state.storyLists
        val page = lists.chatPageStories.updating(chatId) {
            it.copy(items = it.items.sortedWith(newestFirst(storyIds)))
        }
        return state.copy(
            storyLists = lists.copy(
                chatPageStories = page,
                pinnedStoryIds = lists.pinnedStoryIds.putting(chatId, storyIds),
            ),
        )
    }

    private fun StoryListsState.applying(story: Story): StoryListsState {
        val chatId = story.posterChatId
        val pinned = pinnedStoryIds[chatId].orEmpty()
        val page = chatPageStories.updating(chatId) { list ->
            list.applying(story, story.isPostedToChatPage) { it.insertingNewest(story, pinned) }
        }
        val archive = archivedStories.updating(chatId) { list ->
            list.applying(story, belongs = true) { it.insertingNewest(story, pinned = []) }
        }
        // Adapted from TDLib's addStoryAlbumStories, which adds stories to the beginning of an album.
        val albums = albumStories.updatingAll({ it.chatId == chatId }) { key, list ->
            list.applying(story, key.storyAlbumId in story.albumIds) { it.inserted([story] + it.items) }
        }
        val pins = if (story.isPostedToChatPage || story.id !in pinned) {
            pinnedStoryIds
        } else {
            pinnedStoryIds.putting(chatId, pinned - story.id)
        }
        val isSame = page === chatPageStories && archive === archivedStories && albums === albumStories
        return if (isSame && pins === pinnedStoryIds) {
            this
        } else {
            copy(chatPageStories = page, archivedStories = archive, albumStories = albums, pinnedStoryIds = pins)
        }
    }

    private fun StoryListsState.deleting(
        chatId: Long,
        storyId: Int,
    ): StoryListsState {
        val isDeleted: (Story) -> Boolean = { it.id == storyId }
        val pinned = pinnedStoryIds[chatId].orEmpty()
        val pins = if (storyId in pinned) pinnedStoryIds.putting(chatId, pinned - storyId) else pinnedStoryIds
        val page = chatPageStories.updating(chatId) { it.removing(isDeleted) }
        val archive = archivedStories.updating(chatId) { it.removing(isDeleted) }
        val albums = albumStories.updatingAll({ it.chatId == chatId }) { _, list -> list.removing(isDeleted) }
        val isSame = page === chatPageStories && archive === archivedStories && albums === albumStories
        return if (isSame && pins === pinnedStoryIds) {
            this
        } else {
            copy(chatPageStories = page, archivedStories = archive, albumStories = albums, pinnedStoryIds = pins)
        }
    }

    private fun PagedList<Story>.applying(
        story: Story,
        belongs: Boolean,
        inserting: (PagedList<Story>) -> PagedList<Story>,
    ): PagedList<Story> {
        val isPresent = items.any { it.id == story.id }
        return when {
            isPresent && belongs -> replacing(story, Story::id)
            isPresent -> removing { it.id == story.id }
            belongs -> inserting(this)
            else -> this
        }
    }

    private fun PagedList<Story>.insertingNewest(
        story: Story,
        pinned: List<Int>,
    ): PagedList<Story> {
        // Workaround: a story older than the last one loaded waits for its page, as the next page starts there.
        val oldest = items.lastOrNull { it.id !in pinned }
        return if (canLoadMore && oldest != null && story.id < oldest.id) {
            this
        } else {
            inserted((items + story).sortedWith(newestFirst(pinned)))
        }
    }

    private fun PagedList<Story>.inserted(stories: List<Story>) =
        copy(items = stories, totalCount = if (canLoadMore) maxOf(totalCount, stories.size) else stories.size)

    private fun newestFirst(pinned: List<Int>): Comparator<Story> =
        compareBy<Story> { story -> pinned.indexOf(story.id).takeIf { it >= 0 } ?: Int.MAX_VALUE }
            .thenByDescending { it.id }

    private fun <K> PersistentMap<K, PagedList<Story>>.updating(
        key: K,
        transform: (PagedList<Story>) -> PagedList<Story>,
    ): PersistentMap<K, PagedList<Story>> {
        val old = this[key] ?: return this
        val new = transform(old)
        return if (new === old) this else putting(key, new)
    }

    private fun <K> PersistentMap<K, PagedList<Story>>.updatingAll(
        predicate: (K) -> Boolean,
        transform: (K, PagedList<Story>) -> PagedList<Story>,
    ): PersistentMap<K, PagedList<Story>> = entries.fold(this) { all, entry ->
        val new = if (predicate(entry.key)) transform(entry.key, entry.value) else entry.value
        if (new === entry.value) all else all.putting(entry.key, new)
    }
}
