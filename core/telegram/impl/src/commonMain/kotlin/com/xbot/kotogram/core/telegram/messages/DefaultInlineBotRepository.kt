package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.request
import io.xbot.tdlib.api.CallbackQueryAnswer
import io.xbot.tdlib.api.CallbackQueryPayload
import io.xbot.tdlib.api.GetCallbackQueryAnswer
import io.xbot.tdlib.api.GetInlineQueryResults
import io.xbot.tdlib.api.InlineQueryResults
import io.xbot.tdlib.api.Location
import io.xbot.tdlib.client.TdClient

// Adapted from TelegramCore's requestChatContextResults and requestMessageActionCallback.
internal class DefaultInlineBotRepository(
    private val client: TdClient,
) : InlineBotRepository {
    override suspend fun getInlineQueryResults(
        botUserId: Long,
        chatId: Long,
        userLocation: Location?,
        query: String,
        offset: String,
    ): Either<TelegramError, InlineQueryResults> = client.request(
        GetInlineQueryResults(
            botUserId = botUserId,
            chatId = chatId,
            userLocation = userLocation,
            query = query,
            offset = offset,
        ),
    )

    override suspend fun getCallbackQueryAnswer(
        chatId: Long,
        messageId: Long,
        payload: CallbackQueryPayload,
    ): Either<TelegramError, CallbackQueryAnswer> =
        client.request(GetCallbackQueryAnswer(chatId = chatId, messageId = messageId, payload = payload))
}
