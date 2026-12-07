package com.xbot.kotogram.core.telegram.peers

import com.xbot.kotogram.core.telegram.PagedContext
import io.xbot.tdlib.api.ChatEvent
import io.xbot.tdlib.api.ChatEventLogFilters
import io.xbot.tdlib.api.ChatEvents

interface ChatEventLogRepository {
    fun chatEventLogContext(
        chatId: Long,
        query: String,
        filters: ChatEventLogFilters?,
        userIds: List<Long>,
    ): PagedContext<ChatEvent, ChatEvents>
}
