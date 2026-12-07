package com.xbot.kotogram.core.telegram.messages

data class MessageReadState(
    val lastReadInboxMessageId: Long = 0L,
    val lastReadOutboxMessageId: Long = 0L,
)
