package com.xbot.kotogram.core.telegram.wallet

import arrow.core.Either
import com.xbot.kotogram.core.telegram.Loadable
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.cached
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.view
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.acknowledgingTonConnectDisconnects
import com.xbot.kotogram.core.telegram.store.disconnectingTonConnectSession
import com.xbot.kotogram.core.telegram.store.fillingTonConnectSessions
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.xbot.tdlib.api.AnswerTonConnectRequest
import io.xbot.tdlib.api.ClaimTonConnectRequest
import io.xbot.tdlib.api.CreateTonConnectSession
import io.xbot.tdlib.api.DisconnectTonConnectSession
import io.xbot.tdlib.api.GetTonConnectDAppPendingRequests
import io.xbot.tdlib.api.GetTonConnectSessionNextEventId
import io.xbot.tdlib.api.GetTonConnectSessionPendingRequests
import io.xbot.tdlib.api.GetTonConnectSessions
import io.xbot.tdlib.api.SendTonConnectSessionConnectResult
import io.xbot.tdlib.api.SetTonConnectSessionWalletClientId
import io.xbot.tdlib.api.TonConnectChallenge
import io.xbot.tdlib.api.TonConnectRequests
import io.xbot.tdlib.api.TonConnectSession
import io.xbot.tdlib.api.TonConnectSessionEventId
import io.xbot.tdlib.api.UpdateTonWalletTonConnectSessionDisconnectRequired
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map

// Adapted from TelegramCore's WalletTonConnect.swift, over TDLib's TON Connect.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class, binding = binding<TonConnectRepository>())
internal class DefaultTonConnectRepository(
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val store: AccountStore,
    private val client: TdClient,
) : TonConnectRepository {

    override val tonConnectSessionsToDisconnect: Flow<Set<Long>> = store.view {
        it.wallet.tonConnectSessionsToDisconnect
    }

    override fun acknowledgeTonConnectSessionsToDisconnect(sessionIds: Collection<Long>) =
        store.update { it.copy(wallet = it.wallet.acknowledgingTonConnectDisconnects(sessionIds)) }

    override fun tonConnectSessions(): Flow<Loadable<List<TonConnectSession>>> =
        store.cached({ it.wallet.tonConnectSessions }) {
            client.request(GetTonConnectSessions).onRight { found ->
                store.update { state -> state.copy(wallet = state.wallet.fillingTonConnectSessions(found.sessions)) }
            }
        }

    override suspend fun disconnectTonConnectSession(
        sessionId: Long,
        body: ByteArray,
    ): Either<TelegramError, Unit> =
        client.request(DisconnectTonConnectSession(sessionId = sessionId, body = body)).map {
            store.update { state -> state.copy(wallet = state.wallet.disconnectingTonConnectSession(sessionId)) }
        }

    override suspend fun createTonConnectSession(
        dappClientId: String,
        manifestUrl: String,
    ): Either<TelegramError, TonConnectSession> = client.request(
        CreateTonConnectSession(dappClientId = dappClientId, manifestUrl = manifestUrl),
    )

    override suspend fun setTonConnectSessionWalletClientId(
        sessionId: Long,
        walletClientId: String,
    ): Either<TelegramError, TonConnectChallenge> = client.request(
        SetTonConnectSessionWalletClientId(sessionId = sessionId, walletClientId = walletClientId),
    )

    override suspend fun sendTonConnectSessionConnectResult(
        sessionId: Long,
        challengeAnswer: ByteArray,
        isError: Boolean,
        body: ByteArray,
        traceId: String,
    ): Either<TelegramError, Unit> = client.request(
        SendTonConnectSessionConnectResult(
            sessionId = sessionId,
            challengeAnswer = challengeAnswer,
            isError = isError,
            body = body,
            traceId = traceId,
        ),
    ).map { }

    override suspend fun getTonConnectSessionPendingRequests(
        sessionId: Long,
    ): Either<TelegramError, TonConnectRequests> =
        client.request(GetTonConnectSessionPendingRequests(sessionId = sessionId))

    override suspend fun getTonConnectDAppPendingRequests(
        dappClientId: String,
    ): Either<TelegramError, TonConnectRequests> =
        client.request(GetTonConnectDAppPendingRequests(dappClientId = dappClientId))

    override suspend fun claimTonConnectRequest(
        sessionId: Long,
        messageId: Long,
        dappRequestId: String,
        isRejected: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ClaimTonConnectRequest(
            sessionId = sessionId,
            messageId = messageId,
            dappRequestId = dappRequestId,
            isRejected = isRejected,
        ),
    ).map { }

    override suspend fun answerTonConnectRequest(
        sessionId: Long,
        messageId: Long,
        traceId: String,
        body: ByteArray,
    ): Either<TelegramError, Unit> = client.request(
        AnswerTonConnectRequest(sessionId = sessionId, messageId = messageId, traceId = traceId, body = body),
    ).map { }

    override suspend fun getTonConnectSessionNextEventId(
        sessionId: Long,
    ): Either<TelegramError, TonConnectSessionEventId> =
        client.request(GetTonConnectSessionNextEventId(sessionId = sessionId))
}
