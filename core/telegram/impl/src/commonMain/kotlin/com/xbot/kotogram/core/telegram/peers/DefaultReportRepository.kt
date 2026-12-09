package com.xbot.kotogram.core.telegram.peers

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.RemoveChatActionBar
import io.xbot.tdlib.api.ReportChat
import io.xbot.tdlib.api.ReportChatPhoto
import io.xbot.tdlib.api.ReportChatResult
import io.xbot.tdlib.api.ReportMessageReactions
import io.xbot.tdlib.api.ReportReason
import io.xbot.tdlib.api.ReportSupergroupAntiSpamFalsePositive
import io.xbot.tdlib.api.ReportSupergroupSpam

// Adapted from TelegramCore's ReportPeer, over TDLib's reports.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultReportRepository(
    private val client: AccountClient,
) : ReportRepository {
    override suspend fun reportChat(
        chatId: Long,
        optionId: ByteArray,
        messageIds: List<Long>,
        text: String,
    ): Either<TelegramError, ReportChatResult> = client.request(
        ReportChat(chatId = chatId, optionId = optionId, messageIds = messageIds, text = text),
    )

    override suspend fun reportChatPhoto(
        chatId: Long,
        fileId: Int,
        reason: ReportReason,
        text: String,
    ): Either<TelegramError, Unit> = client.request(
        ReportChatPhoto(chatId = chatId, fileId = fileId, reason = reason, text = text),
    ).map { }

    override suspend fun reportSupergroupSpam(
        supergroupId: Long,
        messageIds: List<Long>,
    ): Either<TelegramError, Unit> = client.request(
        ReportSupergroupSpam(supergroupId = supergroupId, messageIds = messageIds),
    ).map { }

    override suspend fun reportSupergroupAntiSpamFalsePositive(
        supergroupId: Long,
        messageId: Long,
    ): Either<TelegramError, Unit> = client.request(
        ReportSupergroupAntiSpamFalsePositive(supergroupId = supergroupId, messageId = messageId),
    ).map { }

    override suspend fun reportMessageReactions(
        chatId: Long,
        messageId: Long,
        senderId: MessageSender,
    ): Either<TelegramError, Unit> = client.request(
        ReportMessageReactions(chatId = chatId, messageId = messageId, senderId = senderId),
    ).map { }

    override suspend fun removeChatActionBar(chatId: Long): Either<TelegramError, Unit> =
        client.request(RemoveChatActionBar(chatId = chatId)).map { }
}
