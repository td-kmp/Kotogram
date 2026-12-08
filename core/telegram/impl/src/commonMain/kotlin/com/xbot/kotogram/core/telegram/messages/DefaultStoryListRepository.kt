package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import arrow.core.recover
import arrow.core.right
import com.xbot.kotogram.core.telegram.Loadable
import com.xbot.kotogram.core.telegram.LoadedList
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.cached
import com.xbot.kotogram.core.telegram.extensions.listContext
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.view
import com.xbot.kotogram.core.telegram.store.AccountState
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.StoryAlbumKey
import com.xbot.kotogram.core.telegram.store.addingStoryAlbum
import com.xbot.kotogram.core.telegram.store.changingStoryAlbum
import com.xbot.kotogram.core.telegram.store.deletingStoryAlbum
import com.xbot.kotogram.core.telegram.store.fillingActiveStories
import com.xbot.kotogram.core.telegram.store.pinningStories
import com.xbot.kotogram.core.telegram.store.renamingStoryAlbum
import com.xbot.kotogram.core.telegram.store.reorderingStoryAlbums
import com.xbot.kotogram.core.telegram.store.withActiveListLoaded
import com.xbot.kotogram.core.telegram.store.withStoryAlbums
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.AddStoryAlbumStories
import io.xbot.tdlib.api.ChatActiveStories
import io.xbot.tdlib.api.CreateStoryAlbum
import io.xbot.tdlib.api.DeleteStoryAlbum
import io.xbot.tdlib.api.FoundStories
import io.xbot.tdlib.api.GetChatActiveStories
import io.xbot.tdlib.api.GetChatArchivedStories
import io.xbot.tdlib.api.GetChatPostedToChatPageStories
import io.xbot.tdlib.api.GetChatStoryAlbums
import io.xbot.tdlib.api.GetStoryAlbumStories
import io.xbot.tdlib.api.LoadActiveStories
import io.xbot.tdlib.api.LocationAddress
import io.xbot.tdlib.api.RemoveStoryAlbumStories
import io.xbot.tdlib.api.ReorderStoryAlbumStories
import io.xbot.tdlib.api.ReorderStoryAlbums
import io.xbot.tdlib.api.SearchPublicStoriesByLocation
import io.xbot.tdlib.api.SearchPublicStoriesByTag
import io.xbot.tdlib.api.SearchPublicStoriesByVenue
import io.xbot.tdlib.api.SetChatActiveStoriesList
import io.xbot.tdlib.api.SetChatPinnedStories
import io.xbot.tdlib.api.SetStoryAlbumName
import io.xbot.tdlib.api.Stories
import io.xbot.tdlib.api.Story
import io.xbot.tdlib.api.StoryAlbum
import io.xbot.tdlib.api.StoryList
import io.xbot.tdlib.api.UpdateStory
import io.xbot.tdlib.api.UpdateStoryDeleted
import io.xbot.tdlib.api.UpdateStoryPostSucceeded
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// Adapted from TelegramCore's StorySubscriptionsContext, PeerExpiringStoryListContext and PeerStoryListContext.
@Suppress("TooManyFunctions")
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultStoryListRepository(
    private val store: AccountStore,
    private val client: TdClient,
) : StoryListRepository {
    private val activeLoading = Mutex()

    override fun activeStories(storyList: StoryList): Flow<LoadedList<ChatActiveStories>> = channelFlow {
        val isLoadedOnce = storyList in store.state.value.storyLists.activeListCanLoadMore
        if (!isLoadedOnce) launch { loadMoreActiveStories(storyList) }
        store.state
            .distinctUntilChanged { old, new ->
                old.activeStories === new.activeStories && old.storyLists === new.storyLists
            }
            .map { activeList(it, storyList) }
            .distinctUntilChanged()
            .collect { send(it) }
    }

    override suspend fun loadMoreActiveStories(storyList: StoryList): Either<TelegramError, Boolean> =
        activeLoading.withLock {
            if (store.state.value.storyLists.activeListCanLoadMore[storyList] == false) return@withLock false.right()
            client.request(LoadActiveStories(storyList = storyList)).map { true }
                .recover { error -> if (error is TelegramError.NotFound) false else raise(error) }
                .onRight { canLoadMore ->
                    store.update { state ->
                        state.copy(storyLists = state.storyLists.withActiveListLoaded(storyList, canLoadMore))
                    }
                }
        }

    override suspend fun setChatActiveStoriesList(
        chatId: Long,
        storyList: StoryList,
    ): Either<TelegramError, Unit> =
        client.request(SetChatActiveStoriesList(chatId = chatId, storyList = storyList)).map { }

    // Workaround: TDLib may answer without an update; an empty answer stays out, as the store drops it.
    override fun chatActiveStories(chatId: Long): Flow<Loadable<ChatActiveStories>> = store.cached({
        it.activeStories[chatId]
    }) {
        client.request(GetChatActiveStories(chatId = chatId)).onRight { stories ->
            if (stories.stories.isNotEmpty()) {
                store.update { it.copy(activeStories = it.activeStories.fillingActiveStories(stories)) }
            }
        }
    }

    override fun chatPostedToChatPageStoriesContext(chatId: Long): PagedContext<Story, Stories> = store.listContext(
        key = chatId,
        slots = { it.storyLists.postedToChatPage },
        setSlots = { copy(storyLists = storyLists.copy(postedToChatPage = it)) },
        load = { loaded ->
            val pinned = loaded.firstPage?.pinnedStoryIds.orEmpty()
            val from = (loaded.list.items.lastOrNull { it.id !in pinned } ?: loaded.list.items.lastOrNull())?.id ?: 0
            client.request(GetChatPostedToChatPageStories(chatId = chatId, fromStoryId = from, limit = PAGE))
        },
        items = Stories::stories,
        identity = Story::id,
        totalCount = Stories::totalCount,
    )

    override suspend fun setChatPinnedStories(
        chatId: Long,
        storyIds: List<Int>,
    ): Either<TelegramError, Unit> = client.request(SetChatPinnedStories(chatId = chatId, storyIds = storyIds)).map {
        store.update { it.copy(storyLists = it.storyLists.pinningStories(chatId, storyIds)) }
    }

    override fun chatArchivedStoriesContext(chatId: Long): PagedContext<Story, Stories> = store.listContext(
        key = chatId,
        slots = { it.storyLists.archived },
        setSlots = { copy(storyLists = storyLists.copy(archived = it)) },
        load = {
            val from = it.list.items.lastOrNull()?.id ?: 0
            client.request(GetChatArchivedStories(chatId = chatId, fromStoryId = from, limit = PAGE))
        },
        items = Stories::stories,
        identity = Story::id,
        totalCount = Stories::totalCount,
    )

    override fun chatStoryAlbums(chatId: Long): Flow<Loadable<List<StoryAlbum>>> =
        store.cached({ it.storyLists.albums[chatId] }, asksAgain = true) {
            client.request(GetChatStoryAlbums(chatId = chatId)).onRight { found ->
                store.update { state ->
                    state.copy(storyLists = state.storyLists.withStoryAlbums(chatId, found.albums))
                }
            }
        }

    override fun storyAlbumStoriesContext(
        chatId: Long,
        storyAlbumId: Int,
    ): PagedContext<Story, Stories> = store.listContext(
        key = StoryAlbumKey(chatId, storyAlbumId),
        slots = { it.storyLists.albumStories },
        setSlots = { copy(storyLists = storyLists.copy(albumStories = it)) },
        load = {
            client.request(GetStoryAlbumStories(chatId, storyAlbumId, offset = it.list.items.size, limit = PAGE))
        },
        items = Stories::stories,
        identity = Story::id,
        totalCount = Stories::totalCount,
    )

    override suspend fun createStoryAlbum(
        storyPosterChatId: Long,
        name: String,
        storyIds: List<Int>,
    ): Either<TelegramError, StoryAlbum> = client.request(
        CreateStoryAlbum(storyPosterChatId = storyPosterChatId, name = name, storyIds = storyIds),
    ).onRight {
        store.update { state -> state.copy(storyLists = state.storyLists.addingStoryAlbum(storyPosterChatId, it)) }
    }

    override suspend fun reorderStoryAlbums(
        chatId: Long,
        storyAlbumIds: List<Int>,
    ): Either<TelegramError, Unit> =
        client.request(ReorderStoryAlbums(chatId = chatId, storyAlbumIds = storyAlbumIds)).map {
            store.update { state ->
                state.copy(storyLists = state.storyLists.reorderingStoryAlbums(chatId, storyAlbumIds))
            }
        }

    override suspend fun deleteStoryAlbum(
        chatId: Long,
        storyAlbumId: Int,
    ): Either<TelegramError, Unit> =
        client.request(DeleteStoryAlbum(chatId = chatId, storyAlbumId = storyAlbumId)).map {
            store.update { state -> state.copy(storyLists = state.storyLists.deletingStoryAlbum(chatId, storyAlbumId)) }
        }

    override suspend fun setStoryAlbumName(
        chatId: Long,
        storyAlbumId: Int,
        name: String,
    ): Either<TelegramError, StoryAlbum> = client.request(
        SetStoryAlbumName(chatId = chatId, storyAlbumId = storyAlbumId, name = name),
    ).onRight { store.update { state -> state.copy(storyLists = state.storyLists.renamingStoryAlbum(chatId, it)) } }

    override suspend fun addStoryAlbumStories(
        chatId: Long,
        storyAlbumId: Int,
        storyIds: List<Int>,
    ): Either<TelegramError, StoryAlbum> = client.request(
        AddStoryAlbumStories(chatId = chatId, storyAlbumId = storyAlbumId, storyIds = storyIds),
    ).onRight { store.update { state -> state.copy(storyLists = state.storyLists.changingStoryAlbum(chatId, it)) } }

    override suspend fun removeStoryAlbumStories(
        chatId: Long,
        storyAlbumId: Int,
        storyIds: List<Int>,
    ): Either<TelegramError, StoryAlbum> = client.request(
        RemoveStoryAlbumStories(chatId = chatId, storyAlbumId = storyAlbumId, storyIds = storyIds),
    ).onRight { store.update { state -> state.copy(storyLists = state.storyLists.changingStoryAlbum(chatId, it)) } }

    override suspend fun reorderStoryAlbumStories(
        chatId: Long,
        storyAlbumId: Int,
        storyIds: List<Int>,
    ): Either<TelegramError, StoryAlbum> = client.request(
        ReorderStoryAlbumStories(chatId = chatId, storyAlbumId = storyAlbumId, storyIds = storyIds),
    ).onRight { store.update { state -> state.copy(storyLists = state.storyLists.changingStoryAlbum(chatId, it)) } }

    override suspend fun searchPublicStoriesByTag(
        storyPosterChatId: Long,
        tag: String,
        offset: String,
        limit: Int,
    ): Either<TelegramError, FoundStories> = client.request(
        SearchPublicStoriesByTag(storyPosterChatId = storyPosterChatId, tag = tag, offset = offset, limit = limit),
    )

    override suspend fun searchPublicStoriesByLocation(
        address: LocationAddress,
        offset: String,
        limit: Int,
    ): Either<TelegramError, FoundStories> =
        client.request(SearchPublicStoriesByLocation(address = address, offset = offset, limit = limit))

    override suspend fun searchPublicStoriesByVenue(
        venueProvider: String,
        venueId: String,
        offset: String,
        limit: Int,
    ): Either<TelegramError, FoundStories> = client.request(
        SearchPublicStoriesByVenue(venueProvider = venueProvider, venueId = venueId, offset = offset, limit = limit),
    )

    private fun activeList(
        state: AccountState,
        storyList: StoryList,
    ): LoadedList<ChatActiveStories> {
        // Copied from TDLib's chatActiveStories.order: 0 keeps the chat out of the story list.
        val items = state.activeStories.values
            .filter { it.list == storyList && it.order != 0L }
            .sortedWith(compareByDescending<ChatActiveStories> { it.order }.thenByDescending { it.chatId })
        val canLoadMore = state.storyLists.activeListCanLoadMore[storyList]
        return LoadedList(
            items = items,
            totalCount = maxOf(state.storyLists.chatCounts[storyList] ?: 0, items.size),
            isComplete = canLoadMore == false,
            isLoading = canLoadMore == null && items.isEmpty(),
        )
    }

    private companion object {
        const val PAGE = 50
    }
}
