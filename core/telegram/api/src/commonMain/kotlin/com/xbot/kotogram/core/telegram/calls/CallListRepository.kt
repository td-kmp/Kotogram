package com.xbot.kotogram.core.telegram.calls

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.FoundMessages
import kotlinx.coroutines.flow.Flow

interface CallListRepository {
    fun callMessages(onlyMissed: Boolean): Flow<FoundMessages?>

    suspend fun loadMoreCallMessages(onlyMissed: Boolean): Either<TelegramError, Boolean>

    suspend fun deleteAllCallMessages(revoke: Boolean): Either<TelegramError, Unit>
}
