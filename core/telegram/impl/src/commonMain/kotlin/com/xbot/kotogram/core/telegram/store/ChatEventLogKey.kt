package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.ChatEventLogFilters

internal data class ChatEventLogKey(
    val chatId: Long,
    val query: String,
    val filters: ChatEventLogFilters?,
    val userIds: List<Long>,
)
