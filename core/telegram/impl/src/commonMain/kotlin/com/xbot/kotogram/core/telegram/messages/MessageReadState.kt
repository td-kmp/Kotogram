package com.xbot.kotogram.core.telegram.messages

internal data class MessageReadState(
    val lastReadInboxMessageId: Long = 0L,
    val lastReadOutboxMessageId: Long = 0L,
)
