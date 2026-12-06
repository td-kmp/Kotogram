package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.ChatAction
import io.xbot.tdlib.api.DraftMessage
import io.xbot.tdlib.api.InputMessageContent
import io.xbot.tdlib.api.InputMessageReplyTo
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.MessageSendOptions
import io.xbot.tdlib.api.MessageTopic
import kotlinx.coroutines.flow.StateFlow

interface MessagesRepository {
    val pendingMessageCount: StateFlow<Map<Long, Int>>

    suspend fun sendMessage(
        chatId: Long,
        topicId: MessageTopic?,
        replyTo: InputMessageReplyTo?,
        options: MessageSendOptions?,
        content: InputMessageContent,
    ): Either<TelegramError, Message>

    suspend fun sendMessageAlbum(
        chatId: Long,
        topicId: MessageTopic?,
        replyTo: InputMessageReplyTo?,
        options: MessageSendOptions?,
        contents: List<InputMessageContent>,
    ): Either<TelegramError, List<Message>>

    @Suppress("LongParameterList")
    suspend fun sendInlineQueryResultMessage(
        chatId: Long,
        topicId: MessageTopic?,
        replyTo: InputMessageReplyTo?,
        options: MessageSendOptions?,
        queryId: Long,
        resultId: String,
        hideViaBot: Boolean,
    ): Either<TelegramError, Message>

    suspend fun resendMessages(
        chatId: Long,
        messageIds: List<Long>,
    ): Either<TelegramError, List<Message>>

    suspend fun editMessageText(
        chatId: Long,
        messageId: Long,
        content: InputMessageContent,
    ): Either<TelegramError, Message>

    suspend fun deleteMessages(
        chatId: Long,
        messageIds: List<Long>,
        revoke: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun forwardMessages(
        chatId: Long,
        topicId: MessageTopic?,
        fromChatId: Long,
        messageIds: List<Long>,
        options: MessageSendOptions?,
        sendCopy: Boolean,
        removeCaption: Boolean,
    ): Either<TelegramError, List<Message>>

    suspend fun viewMessages(
        chatId: Long,
        topicId: MessageTopic?,
        messageIds: List<Long>,
    ): Either<TelegramError, Unit>

    suspend fun setChatDraftMessage(
        chatId: Long,
        topicId: MessageTopic?,
        draftMessage: DraftMessage?,
    ): Either<TelegramError, Unit>

    suspend fun sendChatAction(
        chatId: Long,
        topicId: MessageTopic?,
        action: ChatAction?,
    ): Either<TelegramError, Unit>
}
