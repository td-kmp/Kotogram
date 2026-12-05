package com.xbot.kotogram.core.telegram.messages

internal data class HistoryStart(
    val read: MessageReadState,
    val lastReadWhenUnread: Long?,
    val lastMessageId: Long?,
)
