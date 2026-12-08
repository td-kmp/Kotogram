package com.xbot.kotogram.core.telegram.localization

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import co.touchlab.kermit.Logger
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.LanguagePackInfo
import io.xbot.tdlib.api.TdJson
import kotlinx.coroutines.flow.first
import kotlinx.serialization.SerializationException

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class DataStoreChosenLanguageStore(
    private val preferences: DataStore<Preferences>,
) : ChosenLanguageStore {
    override suspend fun load(): LanguagePackInfo? {
        val json = preferences.data.first()[LANGUAGE] ?: return null
        return try {
            TdJson.decodeFromString(LanguagePackInfo.serializer(), json)
        } catch (e: SerializationException) {
            Logger.e(e) { "The chosen language can't be read" }
            null
        }
    }

    override suspend fun save(info: LanguagePackInfo?) {
        preferences.edit {
            if (info == null) {
                it.remove(LANGUAGE)
            } else {
                it[LANGUAGE] = TdJson.encodeToString(LanguagePackInfo.serializer(), info)
            }
        }
    }

    private companion object {
        val LANGUAGE = stringPreferencesKey("language")
    }
}
