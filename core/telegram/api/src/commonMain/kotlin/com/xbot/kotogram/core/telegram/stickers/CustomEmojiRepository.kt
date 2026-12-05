package com.xbot.kotogram.core.telegram.stickers

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.Sticker

interface CustomEmojiRepository {
    suspend fun stickers(customEmojiIds: Set<Long>): Either<TelegramError, Map<Long, Sticker>>
}
