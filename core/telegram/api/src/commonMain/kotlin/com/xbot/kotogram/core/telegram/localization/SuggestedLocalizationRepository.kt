package com.xbot.kotogram.core.telegram.localization

import kotlinx.coroutines.flow.Flow

interface SuggestedLocalizationRepository {
    fun currentlySuggestedLocalization(extractKeys: List<String>): Flow<SuggestedLocalizationInfo?>

    suspend fun markSuggestedLocalizationAsSeen(languagePackId: String)
}
