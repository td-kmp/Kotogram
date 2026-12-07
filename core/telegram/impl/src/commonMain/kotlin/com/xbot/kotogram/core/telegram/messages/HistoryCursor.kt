package com.xbot.kotogram.core.telegram.messages

internal sealed interface HistoryCursor {
    data object Opening : HistoryCursor

    data class Before(
        val messageId: Long,
    ) : HistoryCursor

    data class After(
        val messageId: Long,
    ) : HistoryCursor
}
