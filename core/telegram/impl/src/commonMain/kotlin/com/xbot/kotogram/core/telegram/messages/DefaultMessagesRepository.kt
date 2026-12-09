package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.viewSource
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.ChatAction
import io.xbot.tdlib.api.ChatMessageSenders
import io.xbot.tdlib.api.DeleteChatHistory
import io.xbot.tdlib.api.DeleteChatMessagesByDate
import io.xbot.tdlib.api.DeleteChatMessagesBySender
import io.xbot.tdlib.api.DeleteMessages
import io.xbot.tdlib.api.DraftMessage
import io.xbot.tdlib.api.EditMessageCaption
import io.xbot.tdlib.api.EditMessageMedia
import io.xbot.tdlib.api.EditMessageText
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.ForwardMessages
import io.xbot.tdlib.api.GetChatAvailableMessageSenders
import io.xbot.tdlib.api.GetMessageLink
import io.xbot.tdlib.api.GetMessageLinkInfo
import io.xbot.tdlib.api.GetMessageProperties
import io.xbot.tdlib.api.GetMessageReadDate
import io.xbot.tdlib.api.GetMessageViewers
import io.xbot.tdlib.api.GetRepliedMessage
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
import io.xbot.tdlib.api.OpenMessageContent
import io.xbot.tdlib.api.ReadAllChatMentions
import io.xbot.tdlib.api.ReadAllChatPollVotes
import io.xbot.tdlib.api.ReadAllChatReactions
import io.xbot.tdlib.api.ResendMessages
import io.xbot.tdlib.api.SendChatAction
import io.xbot.tdlib.api.SendInlineQueryResultMessage
import io.xbot.tdlib.api.SendMessage
import io.xbot.tdlib.api.SendMessageAlbum
import io.xbot.tdlib.api.SetChatDraftMessage
import io.xbot.tdlib.api.SetChatMessageSender
import io.xbot.tdlib.api.ViewMessages
import kotlinx.coroutines.flow.StateFlow

@Suppress("TooManyFunctions")
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultMessagesRepository(
    private val client: AccountClient,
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
    ).map { it.messages.filterNotNull() }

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

    override suspend fun getMessageProperties(
        chatId: Long,
        messageId: Long,
    ): Either<TelegramError, MessageProperties> =
        client.request(GetMessageProperties(chatId = chatId, messageId = messageId))

    override suspend fun getRepliedMessage(
        chatId: Long,
        messageId: Long,
    ): Either<TelegramError, Message> = client.request(GetRepliedMessage(chatId = chatId, messageId = messageId))

    override suspend fun getMessageLink(
        chatId: Long,
        messageId: Long,
        mediaTimestamp: Int,
        checklistTaskId: Int,
        pollOptionId: String,
        forAlbum: Boolean,
        inMessageThread: Boolean,
    ): Either<TelegramError, MessageLink> = client.request(
        GetMessageLink(
            chatId = chatId,
            messageId = messageId,
            mediaTimestamp = mediaTimestamp,
            checklistTaskId = checklistTaskId,
            pollOptionId = pollOptionId,
            forAlbum = forAlbum,
            inMessageThread = inMessageThread,
        ),
    )

    override suspend fun getMessageLinkInfo(url: String): Either<TelegramError, MessageLinkInfo> =
        client.request(GetMessageLinkInfo(url = url))

    override suspend fun getMessageViewers(
        chatId: Long,
        messageId: Long,
    ): Either<TelegramError, MessageViewers> = client.request(GetMessageViewers(chatId = chatId, messageId = messageId))

    override suspend fun getMessageReadDate(
        chatId: Long,
        messageId: Long,
    ): Either<TelegramError, MessageReadDate> =
        client.request(GetMessageReadDate(chatId = chatId, messageId = messageId))

    override suspend fun openMessageContent(
        chatId: Long,
        messageId: Long,
    ): Either<TelegramError, Unit> = client.request(OpenMessageContent(chatId = chatId, messageId = messageId)).map { }

    override suspend fun editMessageCaption(
        chatId: Long,
        messageId: Long,
        caption: FormattedText?,
        showCaptionAboveMedia: Boolean,
    ): Either<TelegramError, Message> = client.request(
        EditMessageCaption(
            chatId = chatId,
            messageId = messageId,
            caption = caption,
            showCaptionAboveMedia = showCaptionAboveMedia,
        ),
    )

    override suspend fun editMessageMedia(
        chatId: Long,
        messageId: Long,
        content: InputMessageContent,
    ): Either<TelegramError, Message> = client.request(
        EditMessageMedia(chatId = chatId, messageId = messageId, inputMessageContent = content),
    )

    override suspend fun resendMessages(
        chatId: Long,
        messageIds: List<Long>,
    ): Either<TelegramError, List<Message?>> =
        client.request(ResendMessages(chatId = chatId, messageIds = messageIds)).map { it.messages }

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
    ): Either<TelegramError, List<Message?>> = client.request(
        ForwardMessages(
            chatId = chatId,
            topicId = topicId,
            fromChatId = fromChatId,
            messageIds = messageIds,
            options = options,
            sendCopy = sendCopy,
            removeCaption = removeCaption,
        ),
    ).map { it.messages }

    override suspend fun viewMessages(
        chatId: Long,
        topicId: MessageTopic?,
        messageIds: List<Long>,
    ): Either<TelegramError, Unit> =
        client.request(ViewMessages(chatId, messageIds, topicId.viewSource, forceRead = false)).map { }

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

    override suspend fun deleteChatHistory(
        chatId: Long,
        removeFromChatList: Boolean,
        revoke: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        DeleteChatHistory(chatId = chatId, removeFromChatList = removeFromChatList, revoke = revoke),
    ).map { }

    override suspend fun deleteChatMessagesBySender(
        chatId: Long,
        senderId: MessageSender,
    ): Either<TelegramError, Unit> = client.request(
        DeleteChatMessagesBySender(chatId = chatId, senderId = senderId),
    ).map { }

    override suspend fun deleteChatMessagesByDate(
        chatId: Long,
        minDate: Int,
        maxDate: Int,
        revoke: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        DeleteChatMessagesByDate(chatId = chatId, minDate = minDate, maxDate = maxDate, revoke = revoke),
    ).map { }

    override suspend fun readAllChatMentions(chatId: Long): Either<TelegramError, Unit> =
        client.request(ReadAllChatMentions(chatId = chatId)).map { }

    override suspend fun readAllChatReactions(chatId: Long): Either<TelegramError, Unit> =
        client.request(ReadAllChatReactions(chatId = chatId)).map { }

    override suspend fun readAllChatPollVotes(chatId: Long): Either<TelegramError, Unit> =
        client.request(ReadAllChatPollVotes(chatId = chatId)).map { }

    override suspend fun getChatAvailableMessageSenders(chatId: Long): Either<TelegramError, ChatMessageSenders> =
        client.request(GetChatAvailableMessageSenders(chatId = chatId))

    override suspend fun setChatMessageSender(
        chatId: Long,
        messageSenderId: MessageSender,
    ): Either<TelegramError, Unit> = client.request(
        SetChatMessageSender(chatId = chatId, messageSenderId = messageSenderId),
    ).map { }
}
