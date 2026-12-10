package com.xbot.kotogram.core.telegram.localization

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

// Adapted from Telegram X's Settings.getLastRecommendedLanguagePackId: one seen suggestion for the whole app.
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class DataStoreSuggestedLocalizationStore(
    private val preferences: DataStore<Preferences>,
) : SuggestedLocalizationStore {
    override val seenLanguagePackId: Flow<String?> = preferences.data.map { it[SEEN] }.distinctUntilChanged()

    override suspend fun markAsSeen(languagePackId: String) {
        preferences.edit { it[SEEN] = languagePackId }
    }

    private companion object {
        val SEEN = stringPreferencesKey("seen_suggested_language")
    }
}
