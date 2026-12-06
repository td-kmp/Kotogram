package com.xbot.kotogram.core.telegram.peers

import arrow.core.Either
import com.xbot.kotogram.core.telegram.PagedList
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.ChatEventLogKey
import com.xbot.kotogram.core.telegram.store.ListPage
import com.xbot.kotogram.core.telegram.store.PagedListLoader
import io.xbot.tdlib.api.ChatEvent
import io.xbot.tdlib.api.ChatEventLogFilters
import io.xbot.tdlib.api.GetChatEventLog
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.Flow

// Adapted from TelegramCore's ChannelAdminEventLogContext, over TDLib's event log.
internal class DefaultChatEventLogRepository(
    store: AccountStore,
    client: TdClient,
) : ChatEventLogRepository {
    private val logs = PagedListLoader(
        store = store,
        lists = { it.peerLists.chatEventLogs },
        withLists = { state, lists -> state.copy(peerLists = state.peerLists.copy(chatEventLogs = lists)) },
        id = ChatEvent::id,
    ) { key, loaded ->
        val request = GetChatEventLog(
            chatId = key.chatId,
            query = key.query,
            fromEventId = loaded.lastOrNull()?.id ?: 0L,
            limit = PAGE,
            filters = key.filters,
            userIds = key.userIds,
        )
        client.request(request).map { ListPage(it.events, totalCount = null) }
    }

    override fun chatEventLog(
        chatId: Long,
        query: String,
        filters: ChatEventLogFilters?,
        userIds: List<Long>,
    ): Flow<PagedList<ChatEvent>> = logs.view(ChatEventLogKey(chatId, query, filters, userIds))

    override suspend fun loadMoreChatEventLog(
        chatId: Long,
        query: String,
        filters: ChatEventLogFilters?,
        userIds: List<Long>,
    ): Either<TelegramError, Boolean> = logs.loadMore(ChatEventLogKey(chatId, query, filters, userIds))

    private companion object {
        const val PAGE = 50
    }
}
