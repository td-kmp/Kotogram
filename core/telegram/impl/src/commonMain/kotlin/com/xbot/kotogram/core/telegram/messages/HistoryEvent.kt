package com.xbot.kotogram.core.telegram.messages

import io.xbot.tdlib.api.Update

internal sealed interface HistoryEvent {
    data class Changed(
        val update: Update,
    ) : HistoryEvent

    data class ReadChanged(
        val read: MessageReadState,
    ) : HistoryEvent

    data class ForegroundChanged(
        val isInForeground: Boolean,
    ) : HistoryEvent
}
