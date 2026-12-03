package com.xbot.kotogram.feature.chats.domain.repository

import arrow.core.Either
import com.xbot.kotogram.feature.chats.domain.model.ChatError

interface ChatSearchRepository {
    suspend fun searchChats(query: String): Either<ChatError, List<Long>>

    suspend fun searchChatsOnServer(query: String): Either<ChatError, List<Long>>

    suspend fun recentlyFoundChats(): Either<ChatError, List<Long>>

    suspend fun addRecentlyFoundChat(chatId: Long): Either<ChatError, Unit>
}
