package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError

interface ChatSearchRepository {
    suspend fun searchChats(query: String): Either<TelegramError, List<Long>>

    suspend fun searchChatsOnServer(query: String): Either<TelegramError, List<Long>>

    suspend fun recentlyFoundChats(): Either<TelegramError, List<Long>>

    suspend fun addRecentlyFoundChat(chatId: Long): Either<TelegramError, Unit>
}
