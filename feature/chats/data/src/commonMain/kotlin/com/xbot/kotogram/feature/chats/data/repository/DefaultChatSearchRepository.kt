package com.xbot.kotogram.feature.chats.data.repository

import arrow.core.Either
import com.xbot.kotogram.core.account.extensions.sendCatching
import com.xbot.kotogram.feature.chats.data.extensions.toChatError
import com.xbot.kotogram.feature.chats.domain.model.ChatError
import com.xbot.kotogram.feature.chats.domain.repository.ChatSearchRepository
import io.xbot.tdlib.api.AddRecentlyFoundChat
import io.xbot.tdlib.api.SearchChats
import io.xbot.tdlib.api.SearchChatsOnServer
import io.xbot.tdlib.api.SearchRecentlyFoundChats
import io.xbot.tdlib.client.TdClient

internal class DefaultChatSearchRepository(
    private val client: TdClient,
) : ChatSearchRepository {

    override suspend fun searchChats(query: String): Either<ChatError, List<Long>> =
        client.sendCatching(SearchChats(query = query, limit = PAGE_SIZE))
            .map { it.chatIds }
            .mapLeft { it.toChatError() }

    override suspend fun searchChatsOnServer(query: String): Either<ChatError, List<Long>> =
        client.sendCatching(SearchChatsOnServer(query = query, limit = PAGE_SIZE))
            .map { it.chatIds }
            .mapLeft { it.toChatError() }

    override suspend fun recentlyFoundChats(): Either<ChatError, List<Long>> =
        client.sendCatching(SearchRecentlyFoundChats(query = "", limit = PAGE_SIZE))
            .map { it.chatIds }
            .mapLeft { it.toChatError() }

    override suspend fun addRecentlyFoundChat(chatId: Long): Either<ChatError, Unit> =
        client.sendCatching(AddRecentlyFoundChat(chatId = chatId))
            .map { }
            .mapLeft { it.toChatError() }

    private companion object {
        const val PAGE_SIZE = 30
    }
}
