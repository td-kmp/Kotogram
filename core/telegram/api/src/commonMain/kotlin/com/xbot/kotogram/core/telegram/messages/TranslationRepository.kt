package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.FormattedText

interface TranslationRepository {
    suspend fun translateText(
        text: FormattedText,
        toLanguageCode: String,
        tone: String,
    ): Either<TelegramError, FormattedText>

    suspend fun translateMessageText(
        chatId: Long,
        messageId: Long,
        toLanguageCode: String,
        tone: String,
    ): Either<TelegramError, FormattedText>
}
