package com.xbot.kotogram.core.telegram.wallet

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.refreshedView
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map

// Adapted from TelegramCore's WalletTonConnect.swift, over TDLib's TON Connect.
internal class DefaultTonConnectRepository(
    private val store: AccountStore,
    private val client: TdClient,
) : TonConnectRepository {
    override val tonConnectSessionsToDisconnect: Flow<List<Long>> = client.updates
        .filterIsInstance<UpdateTonWalletTonConnectSessionDisconnectRequired>()
        .map { it.sessionIds }

    override fun tonConnectSessions(): Flow<List<TonConnectSession>?> =
        store.refreshedView({ it.wallet.tonConnectSessions }) {
            client.request(GetTonConnectSessions).onRight { found ->
                store.update { it.copy(wallet = it.wallet.copy(tonConnectSessions = found.sessions)) }
            }
        }

    override suspend fun disconnectTonConnectSession(
        sessionId: Long,
        body: ByteArray,
    ): Either<TelegramError, Unit> =
        client.request(DisconnectTonConnectSession(sessionId = sessionId, body = body)).map {
            store.update { state ->
                val sessions = state.wallet.tonConnectSessions?.filter { it.id != sessionId }
                state.copy(wallet = state.wallet.copy(tonConnectSessions = sessions))
            }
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
