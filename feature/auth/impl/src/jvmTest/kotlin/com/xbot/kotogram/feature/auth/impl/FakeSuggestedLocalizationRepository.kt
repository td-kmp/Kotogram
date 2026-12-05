package com.xbot.kotogram.feature.auth.impl

import com.xbot.kotogram.core.telegram.localization.SuggestedLocalizationInfo
import com.xbot.kotogram.core.telegram.localization.SuggestedLocalizationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeSuggestedLocalizationRepository : SuggestedLocalizationRepository {
    val suggestion = MutableStateFlow<SuggestedLocalizationInfo?>(null)

    val extractedKeys = mutableListOf<List<String>>()

    val seen = mutableListOf<String>()

    override fun currentlySuggestedLocalization(extractKeys: List<String>): Flow<SuggestedLocalizationInfo?> {
        extractedKeys += extractKeys
        return suggestion
    }

    override suspend fun markSuggestedLocalizationAsSeen(languagePackId: String) {
        seen += languagePackId
    }
}
