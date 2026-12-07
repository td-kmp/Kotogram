package com.xbot.kotogram.core.telegram.privacy

import arrow.core.Either
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.BlockList
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.MessageSenders

interface BlockedPeersRepository {
    fun blockedMessageSendersContext(blockList: BlockList): PagedContext<MessageSender, MessageSenders>

    suspend fun setMessageSenderBlockList(
        senderId: MessageSender,
        blockList: BlockList?,
    ): Either<TelegramError, Unit>

    suspend fun blockMessageSenderFromReplies(
        messageId: Long,
        deleteMessage: Boolean,
        deleteAllMessages: Boolean,
        reportSpam: Boolean,
    ): Either<TelegramError, Unit>
}
