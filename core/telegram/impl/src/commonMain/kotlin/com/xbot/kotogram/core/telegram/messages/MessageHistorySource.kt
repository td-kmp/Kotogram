package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountClient
import io.xbot.tdlib.api.GetChatHistory
import io.xbot.tdlib.api.GetDirectMessagesChatTopicHistory
import io.xbot.tdlib.api.GetForumTopicHistory
import io.xbot.tdlib.api.GetMessageThreadHistory
import io.xbot.tdlib.api.GetSavedMessagesTopicHistory
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.MessageTopic
import io.xbot.tdlib.api.MessageTopicDirectMessages
import io.xbot.tdlib.api.MessageTopicForum
import io.xbot.tdlib.api.MessageTopicSavedMessages
import io.xbot.tdlib.api.MessageTopicThread
import io.xbot.tdlib.api.Messages
import io.xbot.tdlib.api.TdFunction

// Adapted from TelegramCore's ChatLocation: a chat, a forum topic, a reply thread or a topic of Saved Messages.
internal class MessageHistorySource(
    private val client: AccountClient,
    val chatId: Long,
    val topicId: MessageTopic?,
) {
    // Adapted from TelegramCore's message namespaces: a scheduled message isn't part of the history.
    fun contains(message: Message): Boolean = message.chatId == chatId &&
        message.schedulingState == null &&
        (topicId == null || message.topicId == topicId)

    suspend fun latest(limit: Int): Either<TelegramError, List<Message>> = page(fromMessageId = 0L, offset = 0, limit)

    suspend fun around(
        messageId: Long,
        later: Int,
        limit: Int,
    ): Either<TelegramError, List<Message>> = page(messageId, offset = -(later.coerceAtMost(MAX_LATER) + 1), limit)

    suspend fun laterThan(
        messageId: Long,
        limit: Int,
    ): Either<TelegramError, List<Message>> {
        val asked = limit.coerceAtMost(MAX_LATER) + 1
        return page(messageId, offset = -asked, limit = asked).map { page -> page.filter { it.id > messageId } }
    }

    suspend fun earlierThan(
        messageId: Long,
        limit: Int,
    ): Either<TelegramError, List<Message>> =
        page(messageId, offset = 0, limit).map { page -> page.filter { it.id < messageId } }

    private suspend fun page(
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
        return client.request(request).map { it.messages.filterNotNull() }
    }

    private companion object {
        // Copied from TDLib's OrderedMessages::get_history: an offset counts the message itself, and stays above -100.
        const val MAX_LATER = 98
    }
}
