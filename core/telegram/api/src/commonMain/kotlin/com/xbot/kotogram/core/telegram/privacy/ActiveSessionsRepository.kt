package com.xbot.kotogram.core.telegram.privacy

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.Sessions
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface ActiveSessionsRepository {
    val unconfirmedSessions: StateFlow<UnconfirmedSessions>

    fun activeSessions(): Flow<Sessions?>

    suspend fun terminateSession(sessionId: Long): Either<TelegramError, Unit>

    suspend fun terminateAllOtherSessions(): Either<TelegramError, Unit>

    suspend fun confirmSession(sessionId: Long): Either<TelegramError, Unit>

    suspend fun toggleSessionCanAcceptCalls(
        sessionId: Long,
        canAcceptCalls: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun toggleSessionCanAcceptSecretChats(
        sessionId: Long,
        canAcceptSecretChats: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun setInactiveSessionTtl(inactiveSessionTtlDays: Int): Either<TelegramError, Unit>
}
