package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.PagedList
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.listContext
import com.xbot.kotogram.core.telegram.extensions.refreshedView
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountState
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.ChatSearchAction
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.AddRecentlyFoundChat
import io.xbot.tdlib.api.Chat
import io.xbot.tdlib.api.Chats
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Adapted from TelegramCore's recentlySearchedPeers, recentPeers, recommendedChannels and GroupsInCommonContext.
@Suppress("TooManyFunctions")
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultChatSearchRepository(
    private val store: AccountStore,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val client: TdClient,
) : ChatSearchRepository {
    override fun recentlyFoundChats(): Flow<List<Long>> = store.refreshedView({ it.chatSearch.recentlyFoundChatIds }) {
        client.request(SearchRecentlyFoundChats(query = "", limit = PAGE)).onRight { found ->
            store.dispatch(ChatSearchAction.RecentlyFoundLoaded(found.chatIds))
        }
    }

    override fun topChats(category: TopChatCategory): Flow<List<Long>> =
        store.refreshedView({ it.chatSearch.topChatIds[category].orEmpty() }) {
            client.request(GetTopChats(category = category, limit = PAGE)).onRight { found ->
                store.dispatch(ChatSearchAction.TopChatsLoaded(category, found.chatIds))
            }
        }

    override fun chatSimilarChats(chatId: Long): Flow<PagedList<Long>> =
        store.refreshedView({ it.chatSearch.similarChats[chatId] ?: PagedList() }) {
            client.request(GetChatSimilarChats(chatId = chatId)).onRight { found ->
                val similar = PagedList(found.chatIds, found.totalCount, isLoaded = true, canLoadMore = false)
                store.dispatch(ChatSearchAction.SimilarChatsLoaded(chatId, similar))
            }
        }

    override fun botSimilarBots(botUserId: Long): Flow<PagedList<Long>> =
        store.refreshedView({ it.chatSearch.similarBots[botUserId] ?: PagedList() }) {
            client.request(GetBotSimilarBots(botUserId = botUserId)).onRight { found ->
                val similar = PagedList(found.userIds, found.totalCount, isLoaded = true, canLoadMore = false)
                store.dispatch(ChatSearchAction.SimilarBotsLoaded(botUserId, similar))
            }
        }

    override fun recommendedChats(): Flow<List<Long>> = store.refreshedView({ it.chatSearch.recommendedChatIds }) {
        client.request(GetRecommendedChats).onRight { found ->
            store.dispatch(ChatSearchAction.RecommendedLoaded(found.chatIds))
        }
    }

    override fun groupsInCommonContext(userId: Long): PagedContext<Long, Chats> = store.listContext(
        scope = scope,
        load = { client.request(GetGroupsInCommon(userId = userId, offsetChatId = it.last ?: 0L, limit = PAGE)) },
        items = Chats::chatIds,
        identity = { it },
        totalCount = Chats::totalCount,
    )

    override suspend fun searchChats(query: String): Either<TelegramError, List<Long>> =
        client.request(SearchChats(query = query, limit = PAGE)).map { it.chatIds }

    override suspend fun searchChatsOnServer(query: String): Either<TelegramError, List<Long>> =
        client.request(SearchChatsOnServer(query = query, limit = PAGE)).map { it.chatIds }

    override suspend fun addRecentlyFoundChat(chatId: Long): Either<TelegramError, Unit> =
        client.request(AddRecentlyFoundChat(chatId = chatId)).map {
            store.dispatch(ChatSearchAction.RecentlyFoundAdded(chatId))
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
        store.dispatch(ChatSearchAction.TopChatRemoved(category, chatId))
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
            store.dispatch(ChatSearchAction.RecentlyFoundRemoved(chatId))
        }

    override suspend fun clearRecentlyFoundChats(): Either<TelegramError, Unit> =
        client.request(ClearRecentlyFoundChats).map { store.dispatch(ChatSearchAction.RecentlyFoundCleared) }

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

    private companion object {
        const val PAGE = 30
    }
}
