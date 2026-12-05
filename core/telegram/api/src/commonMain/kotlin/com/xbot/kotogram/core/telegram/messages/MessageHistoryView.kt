package com.xbot.kotogram.core.telegram.messages

import io.xbot.tdlib.api.Message

// Adapted from Postbox's MessageHistoryView: a window of a history, newest first, with its read state.
class MessageHistoryView(
    val messages: List<Message>,
    val anchorMessageId: Long?,
    val hasEarlier: Boolean,
    val hasLater: Boolean,
    val isLoading: Boolean,
    val lastReadInboxMessageId: Long,
    val lastReadOutboxMessageId: Long,
)
