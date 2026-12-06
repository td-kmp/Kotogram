package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.InputRichMessage
import io.xbot.tdlib.api.RichMessage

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

    suspend fun translateRichMessage(
        message: InputRichMessage,
        toLanguageCode: String,
        tone: String,
    ): Either<TelegramError, RichMessage>

    suspend fun translateMessageRichMessage(
        chatId: Long,
        messageId: Long,
        toLanguageCode: String,
        tone: String,
    ): Either<TelegramError, RichMessage>
}
