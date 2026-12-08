package com.xbot.kotogram.core.telegram.wallet

import arrow.core.Either
import com.xbot.kotogram.core.telegram.Loadable
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.TonConnectChallenge
import io.xbot.tdlib.api.TonConnectRequests
import io.xbot.tdlib.api.TonConnectSession
import io.xbot.tdlib.api.TonConnectSessionEventId
import kotlinx.coroutines.flow.Flow

interface TonConnectRepository {
    val tonConnectSessionsToDisconnect: Flow<Set<Long>>

    fun acknowledgeTonConnectSessionsToDisconnect(sessionIds: Collection<Long>)

    fun tonConnectSessions(): Flow<Loadable<List<TonConnectSession>>>

    suspend fun disconnectTonConnectSession(
        sessionId: Long,
        body: ByteArray,
    ): Either<TelegramError, Unit>

    suspend fun createTonConnectSession(
        dappClientId: String,
        manifestUrl: String,
    ): Either<TelegramError, TonConnectSession>

    suspend fun setTonConnectSessionWalletClientId(
        sessionId: Long,
        walletClientId: String,
    ): Either<TelegramError, TonConnectChallenge>

    suspend fun sendTonConnectSessionConnectResult(
        sessionId: Long,
        challengeAnswer: ByteArray,
        isError: Boolean,
        body: ByteArray,
        traceId: String,
    ): Either<TelegramError, Unit>

    suspend fun getTonConnectSessionPendingRequests(sessionId: Long): Either<TelegramError, TonConnectRequests>

    suspend fun getTonConnectDAppPendingRequests(dappClientId: String): Either<TelegramError, TonConnectRequests>

    suspend fun claimTonConnectRequest(
        sessionId: Long,
        messageId: Long,
        dappRequestId: String,
        isRejected: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun answerTonConnectRequest(
        sessionId: Long,
        messageId: Long,
        traceId: String,
        body: ByteArray,
    ): Either<TelegramError, Unit>

    suspend fun getTonConnectSessionNextEventId(sessionId: Long): Either<TelegramError, TonConnectSessionEventId>
}
