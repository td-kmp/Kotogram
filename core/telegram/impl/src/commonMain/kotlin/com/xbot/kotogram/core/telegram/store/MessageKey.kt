package com.xbot.kotogram.core.telegram.store

data class MessageKey(
    val chatId: Long,
    val messageId: Long,
)
