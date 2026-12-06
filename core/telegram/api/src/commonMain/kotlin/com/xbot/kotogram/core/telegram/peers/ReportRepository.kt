package com.xbot.kotogram.core.telegram.peers

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.ReportChatResult
import io.xbot.tdlib.api.ReportReason

interface ReportRepository {
    suspend fun reportChat(
        chatId: Long,
        optionId: ByteArray,
        messageIds: List<Long>,
        text: String,
    ): Either<TelegramError, ReportChatResult>

    suspend fun reportChatPhoto(
        chatId: Long,
        fileId: Int,
        reason: ReportReason,
        text: String,
    ): Either<TelegramError, Unit>

    suspend fun reportSupergroupSpam(
        supergroupId: Long,
        messageIds: List<Long>,
    ): Either<TelegramError, Unit>

    suspend fun reportSupergroupAntiSpamFalsePositive(
        supergroupId: Long,
        messageId: Long,
    ): Either<TelegramError, Unit>

    suspend fun reportMessageReactions(
        chatId: Long,
        messageId: Long,
        senderId: MessageSender,
    ): Either<TelegramError, Unit>

    suspend fun removeChatActionBar(chatId: Long): Either<TelegramError, Unit>
}
