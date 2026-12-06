package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.TextCompositionStyle
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

internal class AiComposeState(
    val textCompositionStyles: List<TextCompositionStyle> = [],
    val summaries: PersistentMap<MessageSummaryKey, FormattedText> = persistentMapOf(),
) {
    fun copy(
        textCompositionStyles: List<TextCompositionStyle> = this.textCompositionStyles,
        summaries: PersistentMap<MessageSummaryKey, FormattedText> = this.summaries,
    ) = AiComposeState(textCompositionStyles, summaries)
}
