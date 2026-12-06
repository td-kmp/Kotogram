package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.request
import io.xbot.tdlib.api.ChatAction
import io.xbot.tdlib.api.DeleteMessages
import io.xbot.tdlib.api.DraftMessage
import io.xbot.tdlib.api.EditMessageText
import io.xbot.tdlib.api.ForwardMessages
import io.xbot.tdlib.api.InputMessageContent
import io.xbot.tdlib.api.InputMessageReplyTo
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.MessageSendOptions
import io.xbot.tdlib.api.MessageTopic
import io.xbot.tdlib.api.ResendMessages
import io.xbot.tdlib.api.SendChatAction
import io.xbot.tdlib.api.SendInlineQueryResultMessage
import io.xbot.tdlib.api.SendMessage
import io.xbot.tdlib.api.SendMessageAlbum
import io.xbot.tdlib.api.SetChatDraftMessage
import io.xbot.tdlib.api.ViewMessages
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.StateFlow

internal class DefaultMessagesRepository(
    private val client: TdClient,
    pending: PendingMessages,
) : MessagesRepository {
    override val pendingMessageCount: StateFlow<Map<Long, Int>> = pending.pendingMessageCount

    override suspend fun sendMessage(
        chatId: Long,
        topicId: MessageTopic?,
        replyTo: InputMessageReplyTo?,
        options: MessageSendOptions?,
        content: InputMessageContent,
    ): Either<TelegramError, Message> = client.request(
        SendMessage(
            chatId = chatId,
            topicId = topicId,
            replyTo = replyTo,
            options = options,
            inputMessageContent = content,
        ),
    )

    override suspend fun sendMessageAlbum(
        chatId: Long,
        topicId: MessageTopic?,
        replyTo: InputMessageReplyTo?,
        options: MessageSendOptions?,
        contents: List<InputMessageContent>,
    ): Either<TelegramError, List<Message>> = client.request(
        SendMessageAlbum(
            chatId = chatId,
            topicId = topicId,
            replyTo = replyTo,
            options = options,
            inputMessageContents = contents,
        ),
    ).map { it.messages.orEmpty() }

    override suspend fun sendInlineQueryResultMessage(
        chatId: Long,
        topicId: MessageTopic?,
        replyTo: InputMessageReplyTo?,
        options: MessageSendOptions?,
        queryId: Long,
        resultId: String,
        hideViaBot: Boolean,
    ): Either<TelegramError, Message> = client.request(
        SendInlineQueryResultMessage(
            chatId = chatId,
            topicId = topicId,
            replyTo = replyTo,
            options = options,
            queryId = queryId,
            resultId = resultId,
            hideViaBot = hideViaBot,
        ),
    )

    override suspend fun resendMessages(
        chatId: Long,
        messageIds: List<Long>,
    ): Either<TelegramError, List<Message>> =
        client.request(ResendMessages(chatId = chatId, messageIds = messageIds)).map { it.messages.orEmpty() }

    override suspend fun editMessageText(
        chatId: Long,
        messageId: Long,
        content: InputMessageContent,
    ): Either<TelegramError, Message> =
        client.request(EditMessageText(chatId = chatId, messageId = messageId, inputMessageContent = content))

    override suspend fun deleteMessages(
        chatId: Long,
        messageIds: List<Long>,
        revoke: Boolean,
    ): Either<TelegramError, Unit> =
        client.request(DeleteMessages(chatId = chatId, messageIds = messageIds, revoke = revoke)).map { }

    override suspend fun forwardMessages(
        chatId: Long,
        topicId: MessageTopic?,
        fromChatId: Long,
        messageIds: List<Long>,
        options: MessageSendOptions?,
        sendCopy: Boolean,
        removeCaption: Boolean,
    ): Either<TelegramError, List<Message>> = client.request(
        ForwardMessages(
            chatId = chatId,
            topicId = topicId,
            fromChatId = fromChatId,
            messageIds = messageIds,
            options = options,
            sendCopy = sendCopy,
            removeCaption = removeCaption,
        ),
    ).map { it.messages.orEmpty() }

    override suspend fun viewMessages(
        chatId: Long,
        topicId: MessageTopic?,
        messageIds: List<Long>,
    ): Either<TelegramError, Unit> {
        val source = MessageHistorySource(client, chatId, topicId).viewSource
        return client.request(ViewMessages(chatId, messageIds, source, forceRead = false)).map { }
    }

    override suspend fun setChatDraftMessage(
        chatId: Long,
        topicId: MessageTopic?,
        draftMessage: DraftMessage?,
    ): Either<TelegramError, Unit> =
        client.request(SetChatDraftMessage(chatId = chatId, topicId = topicId, draftMessage = draftMessage)).map { }

    override suspend fun sendChatAction(
        chatId: Long,
        topicId: MessageTopic?,
        action: ChatAction?,
    ): Either<TelegramError, Unit> =
        client.request(SendChatAction(chatId = chatId, topicId = topicId, action = action)).map { }
}
