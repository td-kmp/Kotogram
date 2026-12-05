package com.xbot.kotogram.core.telegram.localization

import io.xbot.tdlib.api.LanguagePackInfo
import io.xbot.tdlib.api.LanguagePackStringValue

// Adapted from TelegramCore's SuggestedLocalizationInfo, with TDLib's packs and strings.
data class SuggestedLocalizationInfo(
    val languagePackId: String,
    val extractedEntries: Map<String, LanguagePackStringValue>,
    val availableLocalizations: List<LanguagePackInfo>,
)
