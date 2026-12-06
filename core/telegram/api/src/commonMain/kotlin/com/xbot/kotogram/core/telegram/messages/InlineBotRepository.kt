package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.CallbackQueryAnswer
import io.xbot.tdlib.api.CallbackQueryPayload
import io.xbot.tdlib.api.InlineQueryResults
import io.xbot.tdlib.api.Location

interface InlineBotRepository {
    suspend fun getInlineQueryResults(
        botUserId: Long,
        chatId: Long,
        userLocation: Location?,
        query: String,
        offset: String,
    ): Either<TelegramError, InlineQueryResults>

    suspend fun getCallbackQueryAnswer(
        chatId: Long,
        messageId: Long,
        payload: CallbackQueryPayload,
    ): Either<TelegramError, CallbackQueryAnswer>
}
