package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.PagedList
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountState
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.ChatSearchState
import com.xbot.kotogram.core.telegram.store.ListPage
import com.xbot.kotogram.core.telegram.store.PagedListLoader
import io.xbot.tdlib.api.AddRecentlyFoundChat
import io.xbot.tdlib.api.Chat
import io.xbot.tdlib.api.ClearRecentlyFoundChats
import io.xbot.tdlib.api.GetBotSimilarBotCount
import io.xbot.tdlib.api.GetBotSimilarBots
import io.xbot.tdlib.api.GetChatSimilarChatCount
import io.xbot.tdlib.api.GetChatSimilarChats
import io.xbot.tdlib.api.GetGroupsInCommon
import io.xbot.tdlib.api.GetRecentlyOpenedChats
import io.xbot.tdlib.api.GetRecommendedChats
import io.xbot.tdlib.api.GetTopChats
import io.xbot.tdlib.api.OpenBotSimilarBot
import io.xbot.tdlib.api.OpenChatSimilarChat
import io.xbot.tdlib.api.RemoveRecentlyFoundChat
import io.xbot.tdlib.api.RemoveTopChat
import io.xbot.tdlib.api.SearchChatTypeFilter
import io.xbot.tdlib.api.SearchChats
import io.xbot.tdlib.api.SearchChatsOnServer
import io.xbot.tdlib.api.SearchPublicChat
import io.xbot.tdlib.api.SearchPublicChats
import io.xbot.tdlib.api.SearchRecentlyFoundChats
import io.xbot.tdlib.api.TopChatCategory
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Adapted from TelegramCore's recentlySearchedPeers, recentPeers, recommendedChannels and GroupsInCommonContext.
@Suppress("TooManyFunctions")
internal class DefaultChatSearchRepository(
    private val store: AccountStore,
    private val client: TdClient,
) : ChatSearchRepository {
    private val commonGroups = PagedListLoader(
        store = store,
        lists = { it.peerLists.groupsInCommon },
        withLists = { state, lists -> state.copy(peerLists = state.peerLists.copy(groupsInCommon = lists)) },
        id = { it },
    ) { userId, loaded ->
        client.request(GetGroupsInCommon(userId = userId, offsetChatId = loaded.lastOrNull() ?: 0L, limit = PAGE))
            .map { ListPage(it.chatIds, it.totalCount) }
    }

    override fun recentlyFoundChats(): Flow<List<Long>> = refreshed({ it.chatSearch.recentlyFoundChatIds }) {
        client.request(SearchRecentlyFoundChats(query = "", limit = PAGE)).onRight { found ->
            editSearch { it.copy(recentlyFoundChatIds = found.chatIds) }
        }
    }

    override fun topChats(category: TopChatCategory): Flow<List<Long>> =
        refreshed({ it.chatSearch.topChatIds[category].orEmpty() }) {
            client.request(GetTopChats(category = category, limit = PAGE)).onRight { found ->
                editSearch { it.copy(topChatIds = it.topChatIds.putting(category, found.chatIds)) }
            }
        }

    override fun chatSimilarChats(chatId: Long): Flow<PagedList<Long>> =
        refreshed({ it.chatSearch.similarChats[chatId] ?: PagedList() }) {
            client.request(GetChatSimilarChats(chatId = chatId)).onRight { found ->
                val similar = PagedList(found.chatIds, found.totalCount, isLoaded = true, canLoadMore = false)
                editSearch { it.copy(similarChats = it.similarChats.putting(chatId, similar)) }
            }
        }

    override fun botSimilarBots(botUserId: Long): Flow<PagedList<Long>> =
        refreshed({ it.chatSearch.similarBots[botUserId] ?: PagedList() }) {
            client.request(GetBotSimilarBots(botUserId = botUserId)).onRight { found ->
                val similar = PagedList(found.userIds, found.totalCount, isLoaded = true, canLoadMore = false)
                editSearch { it.copy(similarBots = it.similarBots.putting(botUserId, similar)) }
            }
        }

    override fun recommendedChats(): Flow<List<Long>> = refreshed({ it.chatSearch.recommendedChatIds }) {
        client.request(GetRecommendedChats).onRight { found ->
            editSearch { it.copy(recommendedChatIds = found.chatIds) }
        }
    }

    override fun groupsInCommon(userId: Long): Flow<PagedList<Long>> = commonGroups.view(userId)

    override suspend fun loadMoreGroupsInCommon(userId: Long): Either<TelegramError, Boolean> =
        commonGroups.loadMore(userId)

    override suspend fun searchChats(query: String): Either<TelegramError, List<Long>> =
        client.request(SearchChats(query = query, limit = PAGE)).map { it.chatIds }

    override suspend fun searchChatsOnServer(query: String): Either<TelegramError, List<Long>> =
        client.request(SearchChatsOnServer(query = query, limit = PAGE)).map { it.chatIds }

    override suspend fun addRecentlyFoundChat(chatId: Long): Either<TelegramError, Unit> =
        client.request(AddRecentlyFoundChat(chatId = chatId)).map {
            editSearch { it.copy(recentlyFoundChatIds = listOf(chatId) + (it.recentlyFoundChatIds - chatId)) }
        }

    override suspend fun searchPublicChat(username: String): Either<TelegramError, Chat> =
        client.request(SearchPublicChat(username = username))

    override suspend fun searchPublicChats(
        query: String,
        typeFilter: SearchChatTypeFilter?,
    ): Either<TelegramError, List<Long>> =
        client.request(SearchPublicChats(query = query, typeFilter = typeFilter)).map { it.chatIds }

    override suspend fun removeTopChat(
        category: TopChatCategory,
        chatId: Long,
    ): Either<TelegramError, Unit> = client.request(RemoveTopChat(category = category, chatId = chatId)).map {
        editSearch { search ->
            val ids = search.topChatIds[category]
            if (ids == null) search else search.copy(topChatIds = search.topChatIds.putting(category, ids - chatId))
        }
    }

    override suspend fun searchRecentlyFoundChats(
        query: String,
        typeFilter: SearchChatTypeFilter?,
        limit: Int,
    ): Either<TelegramError, List<Long>> = client.request(
        SearchRecentlyFoundChats(query = query, typeFilter = typeFilter, limit = limit),
    ).map { it.chatIds }

    override suspend fun removeRecentlyFoundChat(chatId: Long): Either<TelegramError, Unit> =
        client.request(RemoveRecentlyFoundChat(chatId = chatId)).map {
            editSearch { it.copy(recentlyFoundChatIds = it.recentlyFoundChatIds - chatId) }
        }

    override suspend fun clearRecentlyFoundChats(): Either<TelegramError, Unit> =
        client.request(ClearRecentlyFoundChats).map { editSearch { it.copy(recentlyFoundChatIds = []) } }

    override suspend fun getRecentlyOpenedChats(limit: Int): Either<TelegramError, List<Long>> =
        client.request(GetRecentlyOpenedChats(limit = limit)).map { it.chatIds }

    override suspend fun getChatSimilarChatCount(
        chatId: Long,
        returnLocal: Boolean,
    ): Either<TelegramError, Int> =
        client.request(GetChatSimilarChatCount(chatId = chatId, returnLocal = returnLocal)).map { it.count }

    override suspend fun openChatSimilarChat(
        chatId: Long,
        openedChatId: Long,
    ): Either<TelegramError, Unit> =
        client.request(OpenChatSimilarChat(chatId = chatId, openedChatId = openedChatId)).map { }

    override suspend fun getBotSimilarBotCount(
        botUserId: Long,
        returnLocal: Boolean,
    ): Either<TelegramError, Int> =
        client.request(GetBotSimilarBotCount(botUserId = botUserId, returnLocal = returnLocal)).map { it.count }

    override suspend fun openBotSimilarBot(
        botUserId: Long,
        openedBotUserId: Long,
    ): Either<TelegramError, Unit> =
        client.request(OpenBotSimilarBot(botUserId = botUserId, openedBotUserId = openedBotUserId)).map { }

    private fun <T> refreshed(
        read: (AccountState) -> T,
        refresh: suspend () -> Unit,
    ): Flow<T> = channelFlow {
        launch { refresh() }
        store.state.map(read).distinctUntilChanged().collect { send(it) }
    }

    private fun editSearch(transform: (ChatSearchState) -> ChatSearchState) =
        store.update { it.copy(chatSearch = transform(it.chatSearch)) }

    private companion object {
        const val PAGE = 30
    }
}
