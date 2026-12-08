package com.xbot.kotogram.core.telegram.wallet

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.refreshedView
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.TonConnectAction
import com.xbot.kotogram.core.telegram.store.bufferedEvents
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ContributesIntoSet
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
@ContributesIntoSet(AccountScope::class, binding = binding<ManagedOperation>())
internal class DefaultTonConnectRepository(
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val store: AccountStore,
    private val client: TdClient,
) : TonConnectRepository,
    ManagedOperation {
    private val events =
        bufferedEvents<UpdateTonWalletTonConnectSessionDisconnectRequired, List<Long>> { it.sessionIds }

    override val tonConnectSessionsToDisconnect: Flow<List<Long>> = events.events

    override fun tonConnectSessions(): Flow<List<TonConnectSession>?> =
        store.refreshedView({ it.wallet.tonConnectSessions }) {
            client.request(GetTonConnectSessions).onRight { found ->
                store.dispatch(TonConnectAction.SessionsLoaded(found.sessions))
            }
        }

    override suspend fun disconnectTonConnectSession(
        sessionId: Long,
        body: ByteArray,
    ): Either<TelegramError, Unit> =
        client.request(DisconnectTonConnectSession(sessionId = sessionId, body = body)).map {
            store.dispatch(TonConnectAction.SessionDisconnected(sessionId))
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

    override fun start() = events.follow(store, scope)
}
