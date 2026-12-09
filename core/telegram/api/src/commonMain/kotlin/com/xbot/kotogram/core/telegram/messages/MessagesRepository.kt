package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.ChatAction
import io.xbot.tdlib.api.ChatMessageSenders
import io.xbot.tdlib.api.DraftMessage
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.InputMessageContent
import io.xbot.tdlib.api.InputMessageReplyTo
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.MessageLink
import io.xbot.tdlib.api.MessageLinkInfo
import io.xbot.tdlib.api.MessageProperties
import io.xbot.tdlib.api.MessageReadDate
import io.xbot.tdlib.api.MessageSendOptions
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.MessageTopic
import io.xbot.tdlib.api.MessageViewers
import kotlinx.coroutines.flow.StateFlow

@Suppress("TooManyFunctions")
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

    suspend fun getMessageProperties(
        chatId: Long,
        messageId: Long,
    ): Either<TelegramError, MessageProperties>

    suspend fun getRepliedMessage(
        chatId: Long,
        messageId: Long,
    ): Either<TelegramError, Message>

    @Suppress("LongParameterList")
    suspend fun getMessageLink(
        chatId: Long,
        messageId: Long,
        mediaTimestamp: Int,
        checklistTaskId: Int,
        pollOptionId: String,
        forAlbum: Boolean,
        inMessageThread: Boolean,
    ): Either<TelegramError, MessageLink>

    suspend fun getMessageLinkInfo(url: String): Either<TelegramError, MessageLinkInfo>

    suspend fun getMessageViewers(
        chatId: Long,
        messageId: Long,
    ): Either<TelegramError, MessageViewers>

    suspend fun getMessageReadDate(
        chatId: Long,
        messageId: Long,
    ): Either<TelegramError, MessageReadDate>

    suspend fun openMessageContent(
        chatId: Long,
        messageId: Long,
    ): Either<TelegramError, Unit>

    suspend fun editMessageCaption(
        chatId: Long,
        messageId: Long,
        caption: FormattedText?,
        showCaptionAboveMedia: Boolean,
    ): Either<TelegramError, Message>

    suspend fun editMessageMedia(
        chatId: Long,
        messageId: Long,
        content: InputMessageContent,
    ): Either<TelegramError, Message>

    suspend fun resendMessages(
        chatId: Long,
        messageIds: List<Long>,
    ): Either<TelegramError, List<Message?>>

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
    ): Either<TelegramError, List<Message?>>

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

    suspend fun deleteChatHistory(
        chatId: Long,
        removeFromChatList: Boolean,
        revoke: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun deleteChatMessagesBySender(
        chatId: Long,
        senderId: MessageSender,
    ): Either<TelegramError, Unit>

    suspend fun deleteChatMessagesByDate(
        chatId: Long,
        minDate: Int,
        maxDate: Int,
        revoke: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun readAllChatMentions(chatId: Long): Either<TelegramError, Unit>

    suspend fun readAllChatReactions(chatId: Long): Either<TelegramError, Unit>

    suspend fun readAllChatPollVotes(chatId: Long): Either<TelegramError, Unit>

    suspend fun getChatAvailableMessageSenders(chatId: Long): Either<TelegramError, ChatMessageSenders>

    suspend fun setChatMessageSender(
        chatId: Long,
        messageSenderId: MessageSender,
    ): Either<TelegramError, Unit>
}
