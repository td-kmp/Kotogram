package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.TextCompositionStyle
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

internal data class AiComposeState(
    val textCompositionStyles: List<TextCompositionStyle> = [],
    val summaries: PersistentMap<MessageSummaryKey, FormattedText> = persistentMapOf(),
) : StoreState()
