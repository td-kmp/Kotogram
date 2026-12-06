package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.LiveLocation
import io.xbot.tdlib.api.Message
import kotlinx.coroutines.flow.StateFlow

interface LiveLocationRepository {
    val activeLiveLocationMessages: StateFlow<List<Message>>

    suspend fun editMessageLiveLocation(
        chatId: Long,
        messageId: Long,
        location: LiveLocation?,
    ): Either<TelegramError, Message>
}
