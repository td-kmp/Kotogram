package com.xbot.kotogram.core.telegram.store

internal data class MessageKey(
    val chatId: Long,
    val messageId: Long,
)
