package com.xbot.kotogram.core.telegram.peers

import arrow.core.Either
import com.xbot.kotogram.core.telegram.PagedList
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.ChatEvent
import io.xbot.tdlib.api.ChatEventLogFilters
import kotlinx.coroutines.flow.Flow

interface ChatEventLogRepository {
    fun chatEventLog(
        chatId: Long,
        query: String,
        filters: ChatEventLogFilters?,
        userIds: List<Long>,
    ): Flow<PagedList<ChatEvent>>

    suspend fun loadMoreChatEventLog(
        chatId: Long,
        query: String,
        filters: ChatEventLogFilters?,
        userIds: List<Long>,
    ): Either<TelegramError, Boolean>
}
