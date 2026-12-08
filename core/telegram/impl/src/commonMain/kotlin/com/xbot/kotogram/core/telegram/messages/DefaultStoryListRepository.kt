package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import arrow.core.recover
import arrow.core.right
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Invalidate
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Removed
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Updated
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.PagedList
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.askedView
import com.xbot.kotogram.core.telegram.extensions.listContext
import com.xbot.kotogram.core.telegram.extensions.refreshedView
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.view
import com.xbot.kotogram.core.telegram.paging.ListChange
import com.xbot.kotogram.core.telegram.store.AccountState
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.ActiveStoriesLoaded
import com.xbot.kotogram.core.telegram.store.StoryListsAction
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ForScope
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
import kotlinx.coroutines.CoroutineScope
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
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val client: TdClient,
) : StoryListRepository {
    private val activeLoading = Mutex()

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
                    store.dispatch(StoryListsAction.ActiveListLoaded(storyList, canLoadMore))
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
                store.dispatch(ActiveStoriesLoaded(stories))
            }
        }
    }

    override fun chatPostedToChatPageStoriesContext(chatId: Long): PagedContext<Story, Stories> = store.listContext(
        scope = scope,
        load = { loaded ->
            val pinned = loaded.firstPage?.pinnedStoryIds.orEmpty()
            val from = (loaded.items.lastOrNull { it.id !in pinned } ?: loaded.last)?.id ?: 0
            client.request(GetChatPostedToChatPageStories(chatId = chatId, fromStoryId = from, limit = PAGE))
        },
        items = Stories::stories,
        identity = Story::id,
        totalCount = Stories::totalCount,
    ) {
        on<UpdateStory> { placing(chatId, it.story, Story::isPostedToChatPage) }
        on<UpdateStoryPostSucceeded> { placing(chatId, it.story, Story::isPostedToChatPage) }
        on<UpdateStoryDeleted> {
            if (it.storyPosterChatId == chatId &&
                it.storyId in this
            ) Removed(it.storyId) else null
        }
        on<StoryListsAction.Pinned> { if (it.chatId == chatId) arranging(items.ordered(it.storyIds)) else null }
        onFirstPage<StoryListsAction.Pinned> { if (it.chatId == chatId) copy(pinnedStoryIds = it.storyIds) else this }
        onFirstPage<UpdateStoryDeleted> { if (it.storyPosterChatId == chatId) unpinning(it.storyId) else this }
        onFirstPage<UpdateStory> { update ->
            val story = update.story
            if (story.posterChatId == chatId && !story.isPostedToChatPage) unpinning(story.id) else this
        }
    }

    override suspend fun setChatPinnedStories(
        chatId: Long,
        storyIds: List<Int>,
    ): Either<TelegramError, Unit> = client.request(SetChatPinnedStories(chatId = chatId, storyIds = storyIds)).map {
        store.dispatch(StoryListsAction.Pinned(chatId, storyIds))
    }

    override fun chatArchivedStoriesContext(chatId: Long): PagedContext<Story, Stories> = store.listContext(
        scope = scope,
        load = {
            client.request(GetChatArchivedStories(chatId = chatId, fromStoryId = it.last?.id ?: 0, limit = PAGE))
        },
        items = Stories::stories,
        identity = Story::id,
        totalCount = Stories::totalCount,
    ) {
        on<UpdateStory> { placing(chatId, it.story) { true } }
        on<UpdateStoryPostSucceeded> { placing(chatId, it.story) { true } }
        on<UpdateStoryDeleted> {
            if (it.storyPosterChatId == chatId &&
                it.storyId in this
            ) Removed(it.storyId) else null
        }
    }

    override fun chatStoryAlbums(chatId: Long): Flow<List<StoryAlbum>?> =
        store.refreshedView({ it.storyLists.albums[chatId] }) {
            client.request(GetChatStoryAlbums(chatId = chatId)).onRight { found ->
                store.dispatch(StoryListsAction.AlbumsLoaded(chatId, found.albums))
            }
        }

    override fun storyAlbumStoriesContext(
        chatId: Long,
        storyAlbumId: Int,
    ): PagedContext<Story, Stories> = store.listContext(
        scope = scope,
        load = { client.request(GetStoryAlbumStories(chatId, storyAlbumId, offset = it.count, limit = PAGE)) },
        items = Stories::stories,
        identity = Story::id,
        totalCount = Stories::totalCount,
    ) {
        on<UpdateStory> { inAlbum(chatId, storyAlbumId, it.story) }
        on<UpdateStoryPostSucceeded> { inAlbum(chatId, storyAlbumId, it.story) }
        on<UpdateStoryDeleted> {
            if (it.storyPosterChatId == chatId &&
                it.storyId in this
            ) Removed(it.storyId) else null
        }
        on<StoryListsAction.AlbumChanged> {
            if (it.chatId == chatId &&
                it.album.id == storyAlbumId
            ) Invalidate else null
        }
    }

    override suspend fun createStoryAlbum(
        storyPosterChatId: Long,
        name: String,
        storyIds: List<Int>,
    ): Either<TelegramError, StoryAlbum> = client.request(
        CreateStoryAlbum(storyPosterChatId = storyPosterChatId, name = name, storyIds = storyIds),
    ).onRight { store.dispatch(StoryListsAction.AlbumCreated(storyPosterChatId, it)) }

    override suspend fun reorderStoryAlbums(
        chatId: Long,
        storyAlbumIds: List<Int>,
    ): Either<TelegramError, Unit> =
        client.request(ReorderStoryAlbums(chatId = chatId, storyAlbumIds = storyAlbumIds)).map {
            store.dispatch(StoryListsAction.AlbumsReordered(chatId, storyAlbumIds))
        }

    override suspend fun deleteStoryAlbum(
        chatId: Long,
        storyAlbumId: Int,
    ): Either<TelegramError, Unit> =
        client.request(DeleteStoryAlbum(chatId = chatId, storyAlbumId = storyAlbumId)).map {
            store.dispatch(StoryListsAction.AlbumDeleted(chatId, storyAlbumId))
        }

    override suspend fun setStoryAlbumName(
        chatId: Long,
        storyAlbumId: Int,
        name: String,
    ): Either<TelegramError, StoryAlbum> = client.request(
        SetStoryAlbumName(chatId = chatId, storyAlbumId = storyAlbumId, name = name),
    ).onRight { store.dispatch(StoryListsAction.AlbumRenamed(chatId, it)) }

    override suspend fun addStoryAlbumStories(
        chatId: Long,
        storyAlbumId: Int,
        storyIds: List<Int>,
    ): Either<TelegramError, StoryAlbum> = client.request(
        AddStoryAlbumStories(chatId = chatId, storyAlbumId = storyAlbumId, storyIds = storyIds),
    ).onRight { store.dispatch(StoryListsAction.AlbumChanged(chatId, it)) }

    override suspend fun removeStoryAlbumStories(
        chatId: Long,
        storyAlbumId: Int,
        storyIds: List<Int>,
    ): Either<TelegramError, StoryAlbum> = client.request(
        RemoveStoryAlbumStories(chatId = chatId, storyAlbumId = storyAlbumId, storyIds = storyIds),
    ).onRight { store.dispatch(StoryListsAction.AlbumChanged(chatId, it)) }

    override suspend fun reorderStoryAlbumStories(
        chatId: Long,
        storyAlbumId: Int,
        storyIds: List<Int>,
    ): Either<TelegramError, StoryAlbum> = client.request(
        ReorderStoryAlbumStories(chatId = chatId, storyAlbumId = storyAlbumId, storyIds = storyIds),
    ).onRight { store.dispatch(StoryListsAction.AlbumChanged(chatId, it)) }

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

    // Adapted from TelegramCore's PeerStoryListContext: a story joins or leaves by where it's posted, in the list's order.
    private fun ListChange<Story, Stories, Int>.placing(
        chatId: Long,
        story: Story,
        belongs: (Story) -> Boolean,
    ): CursorReactiveEvent<Story, Int>? = when {
        story.posterChatId != chatId || story.isBeingPosted -> null
        !belongs(story) -> if (story.id in this) Removed(story.id) else null
        else -> arranging((items.filter { it.id != story.id } + story).ordered(firstPage?.pinnedStoryIds.orEmpty()))
    }

    // Adapted from TelegramCore's PeerStoryListContext: an album asks its stories again when one joins or leaves it.
    private fun ListChange<Story, Stories, Int>.inAlbum(
        chatId: Long,
        storyAlbumId: Int,
        story: Story,
    ): CursorReactiveEvent<Story, Int>? {
        val belongs = storyAlbumId in story.albumIds
        return when {
            story.posterChatId != chatId || story.isBeingPosted -> null
            story.id in this -> if (belongs) Updated(story) else Invalidate
            belongs -> Invalidate
            else -> null
        }
    }

    // Adapted from TelegramCore's PeerStoryListContext: the pinned stories first, in their order, then the newest.
    private fun List<Story>.ordered(pinnedStoryIds: List<Int>): List<Story> = sortedWith(
        compareBy<Story> { story -> pinnedStoryIds.indexOf(story.id).takeIf { it >= 0 } ?: Int.MAX_VALUE }
            .thenByDescending { it.date },
    )

    private fun Stories.unpinning(storyId: Int): Stories =
        if (storyId in pinnedStoryIds) copy(pinnedStoryIds = pinnedStoryIds - storyId) else this

    private companion object {
        const val PAGE = 50
    }
}
