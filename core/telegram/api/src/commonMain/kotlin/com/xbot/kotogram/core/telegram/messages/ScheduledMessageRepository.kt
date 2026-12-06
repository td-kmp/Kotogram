package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.MessageSchedulingState
import kotlinx.coroutines.flow.Flow

interface ScheduledMessageRepository {
    fun scheduledMessages(chatId: Long): Flow<List<Message>>

    suspend fun editMessageSchedulingState(
        chatId: Long,
        messageId: Long,
        schedulingState: MessageSchedulingState?,
    ): Either<TelegramError, Unit>
}
