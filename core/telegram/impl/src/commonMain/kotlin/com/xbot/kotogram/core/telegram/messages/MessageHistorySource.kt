package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.request
import io.xbot.tdlib.api.GetChatHistory
import io.xbot.tdlib.api.GetDirectMessagesChatTopicHistory
import io.xbot.tdlib.api.GetForumTopicHistory
import io.xbot.tdlib.api.GetMessageThreadHistory
import io.xbot.tdlib.api.GetSavedMessagesTopicHistory
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.MessageSource
import io.xbot.tdlib.api.MessageSourceChatHistory
import io.xbot.tdlib.api.MessageSourceDirectMessagesChatTopicHistory
import io.xbot.tdlib.api.MessageSourceForumTopicHistory
import io.xbot.tdlib.api.MessageSourceMessageThreadHistory
import io.xbot.tdlib.api.MessageTopic
import io.xbot.tdlib.api.MessageTopicDirectMessages
import io.xbot.tdlib.api.MessageTopicForum
import io.xbot.tdlib.api.MessageTopicSavedMessages
import io.xbot.tdlib.api.MessageTopicThread
import io.xbot.tdlib.api.Messages
import io.xbot.tdlib.api.TdFunction
import io.xbot.tdlib.client.TdClient

// Adapted from TelegramCore's ChatLocation: a chat, a forum topic, a reply thread or a topic of Saved Messages.
internal class MessageHistorySource(
    private val client: TdClient,
    val chatId: Long,
    val topicId: MessageTopic?,
) {
    val viewSource: MessageSource = when (topicId) {
        null, is MessageTopicSavedMessages -> MessageSourceChatHistory
        is MessageTopicForum -> MessageSourceForumTopicHistory
        is MessageTopicThread -> MessageSourceMessageThreadHistory
        is MessageTopicDirectMessages -> MessageSourceDirectMessagesChatTopicHistory
    }

    fun contains(message: Message): Boolean =
        message.chatId == chatId && (topicId == null || message.topicId == topicId)

    suspend fun page(
        fromMessageId: Long,
        offset: Int,
        limit: Int,
    ): Either<TelegramError, List<Message>> {
        val request: TdFunction<Messages> = when (topicId) {
            null -> GetChatHistory(chatId, fromMessageId, offset, limit, onlyLocal = false)

            is MessageTopicForum -> GetForumTopicHistory(chatId, topicId.forumTopicId, fromMessageId, offset, limit)

            is MessageTopicThread -> GetMessageThreadHistory(
                chatId,
                topicId.messageThreadId,
                fromMessageId,
                offset,
                limit,
            )

            is MessageTopicSavedMessages ->
                GetSavedMessagesTopicHistory(topicId.savedMessagesTopicId, fromMessageId, offset, limit)

            is MessageTopicDirectMessages ->
                GetDirectMessagesChatTopicHistory(
                    chatId,
                    topicId.directMessagesChatTopicId,
                    fromMessageId,
                    offset,
                    limit,
                )
        }
        return client.request(request).map { it.messages.orEmpty() }
    }
}
