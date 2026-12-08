package com.xbot.kotogram.core.telegram.payments

import arrow.core.Either
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorInsertPosition.Head
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Inserted
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Moved
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Removed
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.offsetContext
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.AffiliateProgramsAction
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.AffiliateProgramParameters
import io.xbot.tdlib.api.AffiliateProgramSortOrder
import io.xbot.tdlib.api.AffiliateType
import io.xbot.tdlib.api.Chat
import io.xbot.tdlib.api.ConnectAffiliateProgram
import io.xbot.tdlib.api.ConnectedAffiliateProgram
import io.xbot.tdlib.api.ConnectedAffiliatePrograms
import io.xbot.tdlib.api.DisconnectAffiliateProgram
import io.xbot.tdlib.api.FoundAffiliateProgram
import io.xbot.tdlib.api.FoundAffiliatePrograms
import io.xbot.tdlib.api.GetConnectedAffiliateProgram
import io.xbot.tdlib.api.GetConnectedAffiliatePrograms
import io.xbot.tdlib.api.SearchAffiliatePrograms
import io.xbot.tdlib.api.SearchChatAffiliateProgram
import io.xbot.tdlib.api.SetChatAffiliateProgram
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow

// Adapted from TelegramCore's EngineSuggestedStarRefBotsContext and EngineConnectedStarRefBotsContext.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultAffiliateProgramRepository(
    private val store: AccountStore,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val client: TdClient,
) : AffiliateProgramRepository {
    override fun foundAffiliateProgramsContext(
        affiliate: AffiliateType,
        sortOrder: AffiliateProgramSortOrder,
    ): PagedContext<FoundAffiliateProgram, FoundAffiliatePrograms> = store.offsetContext(
        scope = scope,
        load = { offset ->
            client.request(
                SearchAffiliatePrograms(affiliate = affiliate, sortOrder = sortOrder, offset = offset, limit = PAGE),
            )
        },
        items = FoundAffiliatePrograms::programs,
        nextOffset = FoundAffiliatePrograms::nextOffset,
        identity = { it.botUserId },
        totalCount = FoundAffiliatePrograms::totalCount,
    )

    override fun connectedAffiliateProgramsContext(
        affiliate: AffiliateType,
    ): PagedContext<ConnectedAffiliateProgram, ConnectedAffiliatePrograms> = store.offsetContext(
        scope = scope,
        load = { client.request(GetConnectedAffiliatePrograms(affiliate = affiliate, offset = it, limit = PAGE)) },
        items = ConnectedAffiliatePrograms::programs,
        nextOffset = ConnectedAffiliatePrograms::nextOffset,
        identity = ConnectedAffiliateProgram::url,
        totalCount = ConnectedAffiliatePrograms::totalCount,
    ) {
        // Adapted from TelegramCore's EngineConnectedStarRefBotsContext.add: a connected program goes first.
        on<AffiliateProgramsAction.Connected> { connected ->
            val program = connected.program
            when {
                connected.affiliate != affiliate -> null
                program.url in this -> Moved(program, Head)
                else -> Inserted(program, Head)
            }
        }
        on<AffiliateProgramsAction.Disconnected> { if (it.affiliate == affiliate) Removed(it.url) else null }
    }

    override suspend fun connectAffiliateProgram(
        affiliate: AffiliateType,
        botUserId: Long,
    ): Either<TelegramError, ConnectedAffiliateProgram> =
        client.request(ConnectAffiliateProgram(affiliate = affiliate, botUserId = botUserId)).onRight {
            store.dispatch(AffiliateProgramsAction.Connected(affiliate, it))
        }

    override suspend fun disconnectAffiliateProgram(
        affiliate: AffiliateType,
        url: String,
    ): Either<TelegramError, ConnectedAffiliateProgram> =
        client.request(DisconnectAffiliateProgram(affiliate = affiliate, url = url)).onRight {
            store.dispatch(AffiliateProgramsAction.Disconnected(affiliate, url))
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
