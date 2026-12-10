package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.Loadable
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.CallbackQueryAnswer
import io.xbot.tdlib.api.CallbackQueryPayload
import io.xbot.tdlib.api.InlineQueryResults
import io.xbot.tdlib.api.KeyboardButtonSource
import io.xbot.tdlib.api.Location
import io.xbot.tdlib.api.Message
import kotlinx.coroutines.flow.Flow

interface InlineBotRepository {
    fun recentInlineBots(): Flow<Loadable<List<Long>>>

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

    suspend fun sendBotStartMessage(
        botUserId: Long,
        chatId: Long,
        parameter: String,
    ): Either<TelegramError, Message>

    suspend fun shareUsersWithBot(
        source: KeyboardButtonSource,
        buttonId: Int,
        sharedUserIds: List<Long>,
        onlyCheck: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun shareChatWithBot(
        source: KeyboardButtonSource,
        buttonId: Int,
        sharedChatId: Long,
        onlyCheck: Boolean,
    ): Either<TelegramError, Unit>
}
