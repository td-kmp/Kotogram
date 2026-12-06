package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.Message

interface PinnedMessageRepository {
    suspend fun pinChatMessage(
        chatId: Long,
        messageId: Long,
        disableNotification: Boolean,
        onlyForSelf: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun unpinChatMessage(
        chatId: Long,
        messageId: Long,
    ): Either<TelegramError, Unit>

    suspend fun unpinAllChatMessages(chatId: Long): Either<TelegramError, Unit>

    suspend fun getChatPinnedMessage(chatId: Long): Either<TelegramError, Message>
}
