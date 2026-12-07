package com.xbot.kotogram.core.telegram.messages

import io.xbot.tdlib.api.Message

internal data class HistoryPage(
    val messages: List<Message>,
    val hasEarlier: Boolean,
    val hasLater: Boolean,
)
