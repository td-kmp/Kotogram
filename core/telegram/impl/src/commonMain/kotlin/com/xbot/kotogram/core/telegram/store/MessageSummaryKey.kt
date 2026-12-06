package com.xbot.kotogram.core.telegram.store

internal data class MessageSummaryKey(
    val chatId: Long,
    val messageId: Long,
    val translateToLanguageCode: String,
    val tone: String,
)
