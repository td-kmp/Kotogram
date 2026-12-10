package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.Loadable
import com.xbot.kotogram.core.telegram.LoadedList
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.Chat
import io.xbot.tdlib.api.Chats
import io.xbot.tdlib.api.SearchChatTypeFilter
import io.xbot.tdlib.api.TopChatCategory
import kotlinx.coroutines.flow.Flow

@Suppress("TooManyFunctions")
interface ChatSearchRepository {
    fun recentlyFoundChats(): Flow<Loadable<List<Long>>>

    fun topChats(category: TopChatCategory): Flow<Loadable<List<Long>>>

    fun chatSimilarChats(chatId: Long): Flow<Loadable<LoadedList<Long>>>

    fun recommendedChats(): Flow<Loadable<List<Long>>>

    fun botSimilarBots(botUserId: Long): Flow<Loadable<LoadedList<Long>>>

    fun groupsInCommonContext(userId: Long): PagedContext<Long, Chats>

    suspend fun searchChats(query: String): Either<TelegramError, List<Long>>

    suspend fun searchChatsOnServer(query: String): Either<TelegramError, List<Long>>

    suspend fun addRecentlyFoundChat(chatId: Long): Either<TelegramError, Unit>

    suspend fun searchPublicChat(username: String): Either<TelegramError, Chat>

    suspend fun searchPublicChats(
        query: String,
        typeFilter: SearchChatTypeFilter?,
    ): Either<TelegramError, List<Long>>

    suspend fun removeTopChat(
        category: TopChatCategory,
        chatId: Long,
    ): Either<TelegramError, Unit>

    suspend fun searchRecentlyFoundChats(
        query: String,
        typeFilter: SearchChatTypeFilter?,
        limit: Int,
    ): Either<TelegramError, List<Long>>

    suspend fun removeRecentlyFoundChat(chatId: Long): Either<TelegramError, Unit>

    suspend fun clearRecentlyFoundChats(): Either<TelegramError, Unit>

    suspend fun getRecentlyOpenedChats(limit: Int): Either<TelegramError, List<Long>>

    suspend fun getChatSimilarChatCount(
        chatId: Long,
        returnLocal: Boolean,
    ): Either<TelegramError, Int>

    suspend fun openChatSimilarChat(
        chatId: Long,
        openedChatId: Long,
    ): Either<TelegramError, Unit>

    suspend fun getBotSimilarBotCount(
        botUserId: Long,
        returnLocal: Boolean,
    ): Either<TelegramError, Int>

    suspend fun openBotSimilarBot(
        botUserId: Long,
        openedBotUserId: Long,
    ): Either<TelegramError, Unit>
}
