package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import arrow.core.recover
import arrow.core.right
import com.xbot.kotogram.core.telegram.PagedList
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.askedView
import com.xbot.kotogram.core.telegram.extensions.refreshedView
import com.xbot.kotogram.core.telegram.extensions.removing
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.view
import com.xbot.kotogram.core.telegram.store.AccountState
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.ListPage
import com.xbot.kotogram.core.telegram.store.PagedListLoader
import com.xbot.kotogram.core.telegram.store.StoryAlbumKey
import com.xbot.kotogram.core.telegram.store.StoryListsReducer
import com.xbot.kotogram.core.telegram.store.StoryListsState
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
import io.xbot.tdlib.api.Story
import io.xbot.tdlib.api.StoryAlbum
import io.xbot.tdlib.api.StoryList
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// Adapted from TelegramCore's StorySubscriptionsContext, PeerExpiringStoryListContext and PeerStoryListContext.
@Suppress("TooManyFunctions")
internal class DefaultStoryListRepository(
    private val store: AccountStore,
    private val client: TdClient,
) : StoryListRepository {
    private val activeLoading = Mutex()

    private val chatPage = PagedListLoader(
        store = store,
        lists = { it.storyLists.chatPageStories },
        withLists = { state, lists -> state.copy(storyLists = state.storyLists.copy(chatPageStories = lists)) },
        id = Story::id,
    ) { chatId, loaded ->
        val pinned = store.state.value.storyLists.pinnedStoryIds[chatId].orEmpty()
        val fromStoryId = if (loaded.isEmpty()) 0 else (loaded.lastOrNull { it.id !in pinned } ?: loaded.last()).id
        client.request(GetChatPostedToChatPageStories(chatId = chatId, fromStoryId = fromStoryId, limit = PAGE))
            .map { page ->
                if (loaded.isEmpty()) {
                    edit { it.copy(pinnedStoryIds = it.pinnedStoryIds.putting(chatId, page.pinnedStoryIds)) }
                }
                ListPage(page.stories, page.totalCount)
            }
    }

    private val archive = PagedListLoader(
        store = store,
        lists = { it.storyLists.archivedStories },
        withLists = { state, lists -> state.copy(storyLists = state.storyLists.copy(archivedStories = lists)) },
        id = Story::id,
    ) { chatId, loaded ->
        val fromStoryId = loaded.lastOrNull()?.id ?: 0
        client.request(GetChatArchivedStories(chatId = chatId, fromStoryId = fromStoryId, limit = PAGE))
            .map { ListPage(it.stories, it.totalCount) }
    }

    private val album = PagedListLoader(
        store = store,
        lists = { it.storyLists.albumStories },
        withLists = { state, lists -> state.copy(storyLists = state.storyLists.copy(albumStories = lists)) },
        id = Story::id,
    ) { key, loaded ->
        val request = GetStoryAlbumStories(
            chatId = key.chatId,
            storyAlbumId = key.storyAlbumId,
            offset = loaded.size,
            limit = PAGE,
        )
        client.request(request).map { ListPage(it.stories, it.totalCount) }
    }

    override fun activeStories(storyList: StoryList): Flow<PagedList<ChatActiveStories>> = channelFlow {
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
                    edit { it.copy(activeListCanLoadMore = it.activeListCanLoadMore.putting(storyList, canLoadMore)) }
                }
        }

    override suspend fun setChatActiveStoriesList(
        chatId: Long,
        storyList: StoryList,
    ): Either<TelegramError, Unit> =
        client.request(SetChatActiveStoriesList(chatId = chatId, storyList = storyList)).map { }

    // Workaround: TDLib may answer without an update; an empty answer stays out, as the store drops it.
    override fun chatActiveStories(chatId: Long): Flow<ChatActiveStories?> = store.askedView({
        it.activeStories[chatId]
    }) {
        client.request(GetChatActiveStories(chatId = chatId)).onRight { stories ->
            if (stories.stories.isNotEmpty()) {
                store.update { state ->
                    val known = state.activeStories
                    if (chatId in known) state else state.copy(activeStories = known.putting(chatId, stories))
                }
            }
        }
    }

    override fun chatPostedToChatPageStories(chatId: Long): Flow<ChatPageStories> = combine(
        chatPage.view(chatId),
        store.state.map { it.storyLists.pinnedStoryIds[chatId].orEmpty() }.distinctUntilChanged(),
    ) { stories, pinned -> ChatPageStories(stories, pinned) }

    override suspend fun loadMoreChatPostedToChatPageStories(chatId: Long): Either<TelegramError, Boolean> =
        chatPage.loadMore(chatId)

    override suspend fun setChatPinnedStories(
        chatId: Long,
        storyIds: List<Int>,
    ): Either<TelegramError, Unit> = client.request(SetChatPinnedStories(chatId = chatId, storyIds = storyIds)).map {
        store.update { StoryListsReducer.withPinnedStories(it, chatId, storyIds) }
    }

    override fun chatArchivedStories(chatId: Long): Flow<PagedList<Story>> = archive.view(chatId)

    override suspend fun loadMoreChatArchivedStories(chatId: Long): Either<TelegramError, Boolean> =
        archive.loadMore(chatId)

    override fun chatStoryAlbums(chatId: Long): Flow<List<StoryAlbum>?> =
        store.refreshedView({ it.storyLists.albums[chatId] }) {
            client.request(GetChatStoryAlbums(chatId = chatId)).onRight { found ->
                edit { it.copy(albums = it.albums.putting(chatId, found.albums)) }
            }
        }

    override fun storyAlbumStories(
        chatId: Long,
        storyAlbumId: Int,
    ): Flow<PagedList<Story>> = album.view(StoryAlbumKey(chatId, storyAlbumId))

    override suspend fun loadMoreStoryAlbumStories(
        chatId: Long,
        storyAlbumId: Int,
    ): Either<TelegramError, Boolean> = album.loadMore(StoryAlbumKey(chatId, storyAlbumId))

    override suspend fun createStoryAlbum(
        storyPosterChatId: Long,
        name: String,
        storyIds: List<Int>,
    ): Either<TelegramError, StoryAlbum> = client.request(
        CreateStoryAlbum(storyPosterChatId = storyPosterChatId, name = name, storyIds = storyIds),
    ).onRight { created -> editAlbums(storyPosterChatId) { it + created } }

    override suspend fun reorderStoryAlbums(
        chatId: Long,
        storyAlbumIds: List<Int>,
    ): Either<TelegramError, Unit> =
        client.request(ReorderStoryAlbums(chatId = chatId, storyAlbumIds = storyAlbumIds)).map {
            editAlbums(chatId) { albums ->
                albums.sortedBy { album -> storyAlbumIds.indexOf(album.id).takeIf { it >= 0 } ?: Int.MAX_VALUE }
            }
        }

    override suspend fun deleteStoryAlbum(
        chatId: Long,
        storyAlbumId: Int,
    ): Either<TelegramError, Unit> =
        client.request(DeleteStoryAlbum(chatId = chatId, storyAlbumId = storyAlbumId)).map {
            editAlbums(chatId) { albums -> albums.filter { it.id != storyAlbumId } }
        }

    override suspend fun setStoryAlbumName(
        chatId: Long,
        storyAlbumId: Int,
        name: String,
    ): Either<TelegramError, StoryAlbum> = client.request(
        SetStoryAlbumName(chatId = chatId, storyAlbumId = storyAlbumId, name = name),
    ).onRight { changed -> replaceAlbum(chatId, changed) }

    override suspend fun addStoryAlbumStories(
        chatId: Long,
        storyAlbumId: Int,
        storyIds: List<Int>,
    ): Either<TelegramError, StoryAlbum> = client.request(
        AddStoryAlbumStories(chatId = chatId, storyAlbumId = storyAlbumId, storyIds = storyIds),
    ).onRight { changed ->
        replaceAlbum(chatId, changed)
        album.refresh { it == StoryAlbumKey(chatId, storyAlbumId) }
    }

    override suspend fun removeStoryAlbumStories(
        chatId: Long,
        storyAlbumId: Int,
        storyIds: List<Int>,
    ): Either<TelegramError, StoryAlbum> = client.request(
        RemoveStoryAlbumStories(chatId = chatId, storyAlbumId = storyAlbumId, storyIds = storyIds),
    ).onRight { changed ->
        replaceAlbum(chatId, changed)
        // Adapted from TelegramCore's StoryListContext, where a story taken out of a folder leaves the folder's list.
        album.edit { key, list ->
            if (key == StoryAlbumKey(chatId, storyAlbumId)) list.removing { it.id in storyIds } else list
        }
    }

    override suspend fun reorderStoryAlbumStories(
        chatId: Long,
        storyAlbumId: Int,
        storyIds: List<Int>,
    ): Either<TelegramError, StoryAlbum> = client.request(
        ReorderStoryAlbumStories(chatId = chatId, storyAlbumId = storyAlbumId, storyIds = storyIds),
    ).onRight { changed ->
        replaceAlbum(chatId, changed)
        // Adapted from TDLib's reorderStoryAlbumStories: the given stories go first, the rest keep their order.
        album.edit { key, list ->
            if (key != StoryAlbumKey(chatId, storyAlbumId)) {
                list
            } else {
                val moved = storyIds.mapNotNull { id -> list.items.firstOrNull { it.id == id } }
                list.copy(items = moved + list.items.filter { it.id !in storyIds })
            }
        }
    }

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
    ): PagedList<ChatActiveStories> {
        // Copied from TDLib's chatActiveStories.order: 0 keeps the chat out of the story list.
        val items = state.activeStories.values
            .filter { it.list == storyList && it.order != 0L }
            .sortedWith(compareByDescending<ChatActiveStories> { it.order }.thenByDescending { it.chatId })
        val canLoadMore = state.storyLists.activeListCanLoadMore[storyList]
        return PagedList(
            items = items,
            totalCount = maxOf(state.storyLists.chatCounts[storyList] ?: 0, items.size),
            isLoaded = canLoadMore != null || items.isNotEmpty(),
            canLoadMore = canLoadMore ?: true,
        )
    }

    private fun replaceAlbum(
        chatId: Long,
        changed: StoryAlbum,
    ) = editAlbums(chatId) { albums -> albums.map { if (it.id == changed.id) changed else it } }

    private fun editAlbums(
        chatId: Long,
        transform: (List<StoryAlbum>) -> List<StoryAlbum>,
    ) = edit { lists ->
        val albums = lists.albums[chatId]
        if (albums == null) lists else lists.copy(albums = lists.albums.putting(chatId, transform(albums)))
    }

    private fun edit(transform: (StoryListsState) -> StoryListsState) =
        store.update { it.copy(storyLists = transform(it.storyLists)) }

    private companion object {
        const val PAGE = 50
    }
}
