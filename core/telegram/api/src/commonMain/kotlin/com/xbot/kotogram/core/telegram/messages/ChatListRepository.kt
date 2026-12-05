package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.ChatList
import kotlinx.coroutines.flow.Flow

interface ChatListRepository {
    fun chatList(list: ChatList): Flow<List<ChatListEntry>>

    suspend fun loadMore(list: ChatList): Either<TelegramError, Boolean>

    fun archive(): Flow<ArchiveSummary?>

    fun forumTopicList(chatId: Long): Flow<List<ChatListEntry>>

    suspend fun loadMoreForumTopics(chatId: Long): Either<TelegramError, Boolean>

    fun chatListEntries(chatIds: List<Long>): Flow<List<ChatListEntry>>

    suspend fun loadStories(): Either<TelegramError, Unit>

    suspend fun markAllChatsAsRead(list: ChatList): Either<TelegramError, Unit>

    suspend fun togglePeersUnreadMark(
        chatIds: List<Long>,
        isMarkedAsUnread: Boolean,
    ): Either<TelegramError, Unit>
}
