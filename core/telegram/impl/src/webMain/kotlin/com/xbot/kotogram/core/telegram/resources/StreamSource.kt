package com.xbot.kotogram.core.telegram.resources

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError

internal fun interface StreamSource {
    suspend fun part(
        fileId: Int,
        start: Long,
        end: Long,
    ): Either<TelegramError, StreamPart>
}
