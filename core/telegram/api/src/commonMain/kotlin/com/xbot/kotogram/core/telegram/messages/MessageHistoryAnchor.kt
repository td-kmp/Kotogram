package com.xbot.kotogram.core.telegram.messages

// Adapted from Postbox's HistoryViewInputAnchor: where a history window sits.
sealed interface MessageHistoryAnchor {
    data object Unread : MessageHistoryAnchor

    data object UpperBound : MessageHistoryAnchor

    data class Message(
        val messageId: Long,
    ) : MessageHistoryAnchor
}
