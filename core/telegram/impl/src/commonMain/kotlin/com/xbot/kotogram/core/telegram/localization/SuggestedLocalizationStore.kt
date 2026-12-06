package com.xbot.kotogram.core.telegram.localization

import kotlinx.coroutines.flow.Flow

internal interface SuggestedLocalizationStore {
    val seenLanguagePackId: Flow<String?>

    suspend fun markAsSeen(languagePackId: String)
}
