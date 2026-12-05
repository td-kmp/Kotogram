package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.request
import io.xbot.tdlib.api.AddRecentlyFoundChat
import io.xbot.tdlib.api.SearchChats
import io.xbot.tdlib.api.SearchChatsOnServer
import io.xbot.tdlib.api.SearchRecentlyFoundChats
import io.xbot.tdlib.client.TdClient

internal class DefaultChatSearchRepository(
    private val client: TdClient,
) : ChatSearchRepository {
    override suspend fun searchChats(query: String): Either<TelegramError, List<Long>> =
        client.request(SearchChats(query = query, limit = PAGE)).map { it.chatIds }

    override suspend fun searchChatsOnServer(query: String): Either<TelegramError, List<Long>> =
        client.request(SearchChatsOnServer(query = query, limit = PAGE)).map { it.chatIds }

    override suspend fun recentlyFoundChats(): Either<TelegramError, List<Long>> =
        client.request(SearchRecentlyFoundChats(query = "", limit = PAGE)).map { it.chatIds }

    override suspend fun addRecentlyFoundChat(chatId: Long): Either<TelegramError, Unit> =
        client.request(AddRecentlyFoundChat(chatId = chatId)).map { }

    private companion object {
        const val PAGE = 30
    }
}
