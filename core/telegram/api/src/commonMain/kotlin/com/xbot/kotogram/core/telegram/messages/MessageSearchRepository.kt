package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.ChatList
import io.xbot.tdlib.api.FoundChatMessages
import io.xbot.tdlib.api.FoundMessages
import io.xbot.tdlib.api.MessageCalendar
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.MessageTopic
import io.xbot.tdlib.api.SearchMessagesChatTypeFilter
import io.xbot.tdlib.api.SearchMessagesFilter

interface MessageSearchRepository {
    @Suppress("LongParameterList")
    suspend fun searchChatMessages(
        chatId: Long,
        topicId: MessageTopic?,
        query: String,
        senderId: MessageSender?,
        fromMessageId: Long,
        offset: Int,
        limit: Int,
        filter: SearchMessagesFilter?,
    ): Either<TelegramError, FoundChatMessages>

    @Suppress("LongParameterList")
    suspend fun searchMessages(
        chatList: ChatList?,
        query: String,
        offset: String,
        limit: Int,
        filter: SearchMessagesFilter?,
        chatTypeFilter: SearchMessagesChatTypeFilter?,
        minDate: Int,
        maxDate: Int,
    ): Either<TelegramError, FoundMessages>

    suspend fun searchSecretMessages(
        chatId: Long,
        query: String,
        offset: String,
        limit: Int,
        filter: SearchMessagesFilter?,
    ): Either<TelegramError, FoundMessages>

    suspend fun getChatMessageCount(
        chatId: Long,
        topicId: MessageTopic?,
        filter: SearchMessagesFilter,
        returnLocal: Boolean,
    ): Either<TelegramError, Int>

    suspend fun getChatMessageCalendar(
        chatId: Long,
        topicId: MessageTopic?,
        filter: SearchMessagesFilter,
        fromMessageId: Long,
    ): Either<TelegramError, MessageCalendar>
}
