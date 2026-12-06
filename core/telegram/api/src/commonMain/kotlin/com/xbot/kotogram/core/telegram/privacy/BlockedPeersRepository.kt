package com.xbot.kotogram.core.telegram.privacy

import arrow.core.Either
import com.xbot.kotogram.core.telegram.PagedList
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.BlockList
import io.xbot.tdlib.api.MessageSender
import kotlinx.coroutines.flow.Flow

interface BlockedPeersRepository {
    fun blockedMessageSenders(blockList: BlockList): Flow<PagedList<MessageSender>>

    suspend fun loadMoreBlockedMessageSenders(blockList: BlockList): Either<TelegramError, Boolean>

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
