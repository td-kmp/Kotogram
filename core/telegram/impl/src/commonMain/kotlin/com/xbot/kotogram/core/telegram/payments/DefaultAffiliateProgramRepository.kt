package com.xbot.kotogram.core.telegram.payments

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.appending
import com.xbot.kotogram.core.telegram.extensions.connecting
import com.xbot.kotogram.core.telegram.extensions.disconnecting
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.FoundAffiliateProgramsKey
import com.xbot.kotogram.core.telegram.store.PageLoader
import io.xbot.tdlib.api.AffiliateProgramParameters
import io.xbot.tdlib.api.AffiliateProgramSortOrder
import io.xbot.tdlib.api.AffiliateType
import io.xbot.tdlib.api.Chat
import io.xbot.tdlib.api.ConnectAffiliateProgram
import io.xbot.tdlib.api.ConnectedAffiliateProgram
import io.xbot.tdlib.api.ConnectedAffiliatePrograms
import io.xbot.tdlib.api.DisconnectAffiliateProgram
import io.xbot.tdlib.api.FoundAffiliatePrograms
import io.xbot.tdlib.api.GetConnectedAffiliateProgram
import io.xbot.tdlib.api.GetConnectedAffiliatePrograms
import io.xbot.tdlib.api.SearchAffiliatePrograms
import io.xbot.tdlib.api.SearchChatAffiliateProgram
import io.xbot.tdlib.api.SetChatAffiliateProgram
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.Flow

// Adapted from TelegramCore's EngineSuggestedStarRefBotsContext and EngineConnectedStarRefBotsContext.
internal class DefaultAffiliateProgramRepository(
    store: AccountStore,
    private val client: TdClient,
) : AffiliateProgramRepository {
    private val found = PageLoader(
        store = store,
        pages = { it.payments.foundAffiliatePrograms },
        withPages = { state, pages -> state.copy(payments = state.payments.copy(foundAffiliatePrograms = pages)) },
        nextOffset = FoundAffiliatePrograms::nextOffset,
        appending = FoundAffiliatePrograms::appending,
    ) { key, offset ->
        val request = SearchAffiliatePrograms(
            affiliate = key.affiliate,
            sortOrder = key.sortOrder,
            offset = offset,
            limit = PAGE,
        )
        client.request(request)
    }

    private val connected = PageLoader(
        store = store,
        pages = { it.payments.connectedAffiliatePrograms },
        withPages = { state, pages ->
            state.copy(payments = state.payments.copy(connectedAffiliatePrograms = pages))
        },
        nextOffset = ConnectedAffiliatePrograms::nextOffset,
        appending = ConnectedAffiliatePrograms::appending,
    ) { affiliate, offset ->
        client.request(GetConnectedAffiliatePrograms(affiliate = affiliate, offset = offset, limit = PAGE))
    }

    override fun foundAffiliatePrograms(
        affiliate: AffiliateType,
        sortOrder: AffiliateProgramSortOrder,
    ): Flow<FoundAffiliatePrograms?> = found.view(FoundAffiliateProgramsKey(affiliate, sortOrder))

    override suspend fun loadMoreFoundAffiliatePrograms(
        affiliate: AffiliateType,
        sortOrder: AffiliateProgramSortOrder,
    ): Either<TelegramError, Boolean> = found.loadMore(FoundAffiliateProgramsKey(affiliate, sortOrder))

    override fun connectedAffiliatePrograms(affiliate: AffiliateType): Flow<ConnectedAffiliatePrograms?> =
        connected.view(affiliate)

    override suspend fun loadMoreConnectedAffiliatePrograms(affiliate: AffiliateType): Either<TelegramError, Boolean> =
        connected.loadMore(affiliate)

    override suspend fun connectAffiliateProgram(
        affiliate: AffiliateType,
        botUserId: Long,
    ): Either<TelegramError, ConnectedAffiliateProgram> =
        client.request(ConnectAffiliateProgram(affiliate = affiliate, botUserId = botUserId)).onRight { program ->
            connected.edit { key, programs -> if (key == affiliate) programs.connecting(program) else programs }
        }

    override suspend fun disconnectAffiliateProgram(
        affiliate: AffiliateType,
        url: String,
    ): Either<TelegramError, ConnectedAffiliateProgram> =
        client.request(DisconnectAffiliateProgram(affiliate = affiliate, url = url)).onRight {
            connected.edit { key, programs -> if (key == affiliate) programs.disconnecting(url) else programs }
        }

    override suspend fun getConnectedAffiliateProgram(
        affiliate: AffiliateType,
        botUserId: Long,
    ): Either<TelegramError, ConnectedAffiliateProgram> =
        client.request(GetConnectedAffiliateProgram(affiliate = affiliate, botUserId = botUserId))

    override suspend fun searchChatAffiliateProgram(
        username: String,
        referrer: String,
    ): Either<TelegramError, Chat> =
        client.request(SearchChatAffiliateProgram(username = username, referrer = referrer))

    override suspend fun setChatAffiliateProgram(
        chatId: Long,
        parameters: AffiliateProgramParameters?,
    ): Either<TelegramError, Unit> =
        client.request(SetChatAffiliateProgram(chatId = chatId, parameters = parameters)).map { }

    private companion object {
        const val PAGE = 50
    }
}
