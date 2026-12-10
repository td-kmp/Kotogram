package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.ChatList
import io.xbot.tdlib.api.FoundChatMessages
import io.xbot.tdlib.api.FoundMessages
import io.xbot.tdlib.api.GetChatMessageCalendar
import io.xbot.tdlib.api.GetChatMessageCount
import io.xbot.tdlib.api.MessageCalendar
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.MessageTopic
import io.xbot.tdlib.api.SearchChatMessages
import io.xbot.tdlib.api.SearchMessages
import io.xbot.tdlib.api.SearchMessagesChatTypeFilter
import io.xbot.tdlib.api.SearchMessagesFilter
import io.xbot.tdlib.api.SearchSecretMessages

// Adapted from TelegramCore's searchMessages, over TDLib's searches.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultMessageSearchRepository(
    private val client: AccountClient,
) : MessageSearchRepository {
    override suspend fun searchChatMessages(
        chatId: Long,
        topicId: MessageTopic?,
        query: String,
        senderId: MessageSender?,
        fromMessageId: Long,
        offset: Int,
        limit: Int,
        filter: SearchMessagesFilter?,
    ): Either<TelegramError, FoundChatMessages> = client.request(
        SearchChatMessages(
            chatId = chatId,
            topicId = topicId,
            query = query,
            senderId = senderId,
            fromMessageId = fromMessageId,
            offset = offset,
            limit = limit,
            filter = filter,
        ),
    )

    override suspend fun searchMessages(
        chatList: ChatList?,
        query: String,
        offset: String,
        limit: Int,
        filter: SearchMessagesFilter?,
        chatTypeFilter: SearchMessagesChatTypeFilter?,
        minDate: Int,
        maxDate: Int,
    ): Either<TelegramError, FoundMessages> = client.request(
        SearchMessages(
            chatList = chatList,
            query = query,
            offset = offset,
            limit = limit,
            filter = filter,
            chatTypeFilter = chatTypeFilter,
            minDate = minDate,
            maxDate = maxDate,
        ),
    )

    override suspend fun searchSecretMessages(
        chatId: Long,
        query: String,
        offset: String,
        limit: Int,
        filter: SearchMessagesFilter?,
    ): Either<TelegramError, FoundMessages> = client.request(
        SearchSecretMessages(chatId = chatId, query = query, offset = offset, limit = limit, filter = filter),
    )

    override suspend fun getChatMessageCount(
        chatId: Long,
        topicId: MessageTopic?,
        filter: SearchMessagesFilter,
        returnLocal: Boolean,
    ): Either<TelegramError, Int> = client.request(
        GetChatMessageCount(chatId = chatId, topicId = topicId, filter = filter, returnLocal = returnLocal),
    ).map { it.count }

    override suspend fun getChatMessageCalendar(
        chatId: Long,
        topicId: MessageTopic?,
        filter: SearchMessagesFilter,
        fromMessageId: Long,
    ): Either<TelegramError, MessageCalendar> = client.request(
        GetChatMessageCalendar(chatId = chatId, topicId = topicId, filter = filter, fromMessageId = fromMessageId),
    )
}
