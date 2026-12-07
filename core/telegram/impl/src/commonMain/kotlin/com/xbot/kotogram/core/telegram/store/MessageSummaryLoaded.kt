package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.FormattedText

internal data class MessageSummaryLoaded(
    val key: MessageSummaryKey,
    val summary: FormattedText,
) : AccountAction
