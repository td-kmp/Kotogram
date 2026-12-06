package com.xbot.kotogram.core.telegram.calls

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.appending
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.PageLoader
import io.xbot.tdlib.api.DeleteAllCallMessages
import io.xbot.tdlib.api.FoundMessages
import io.xbot.tdlib.api.SearchCallMessages
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.Flow

// Adapted from TelegramCore's CallList: the call history as live pages, all calls or the missed ones.
internal class DefaultCallListRepository(
    store: AccountStore,
    private val client: TdClient,
) : CallListRepository {
    private val history = PageLoader(
        store = store,
        pages = { it.calls.callMessages },
        withPages = { state, pages -> state.copy(calls = state.calls.copy(callMessages = pages)) },
        nextOffset = FoundMessages::nextOffset,
        appending = FoundMessages::appending,
    ) { onlyMissed, offset ->
        client.request(SearchCallMessages(offset = offset, limit = PAGE, onlyMissed = onlyMissed))
    }

    override fun callMessages(onlyMissed: Boolean): Flow<FoundMessages?> = history.view(onlyMissed)

    override suspend fun loadMoreCallMessages(onlyMissed: Boolean): Either<TelegramError, Boolean> =
        history.loadMore(onlyMissed)

    override suspend fun deleteAllCallMessages(revoke: Boolean): Either<TelegramError, Unit> =
        client.request(DeleteAllCallMessages(revoke = revoke)).map {
            history.edit { _, found -> found.copy(messages = [], totalCount = 0, nextOffset = "") }
        }

    private companion object {
        const val PAGE = 50
    }
}
