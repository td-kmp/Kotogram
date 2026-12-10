package com.xbot.kotogram.core.telegram.notifications

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import co.touchlab.kermit.Logger
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.TdJson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

// Adapted from TelegramUIPreferences' updateInAppNotificationSettingsInteractively, kept with the app's preferences.
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class DefaultInAppNotificationSettingsRepository(
    @ForScope(AppScope::class) appScope: CoroutineScope,
    private val preferences: DataStore<Preferences>,
) : InAppNotificationSettingsRepository {
    override val inAppNotificationSettings: StateFlow<InAppNotificationSettings> = preferences.data
        .map { decode(it[IN_APP_NOTIFICATION_SETTINGS]) }
        .stateIn(appScope, SharingStarted.Eagerly, InAppNotificationSettings())

    override suspend fun updateInAppNotificationSettings(
        transform: (InAppNotificationSettings) -> InAppNotificationSettings,
    ) {
        preferences.edit {
            val updated = transform(decode(it[IN_APP_NOTIFICATION_SETTINGS]))
            it[IN_APP_NOTIFICATION_SETTINGS] = TdJson.encodeToString(InAppNotificationSettings.serializer(), updated)
        }
    }

    private fun decode(json: String?): InAppNotificationSettings = json?.let {
        try {
            TdJson.decodeFromString(InAppNotificationSettings.serializer(), it)
        } catch (e: IllegalArgumentException) {
            Logger.e(e) { "The stored notification settings can't be read; they start over" }
            null
        }
    } ?: InAppNotificationSettings()

    private companion object {
        val IN_APP_NOTIFICATION_SETTINGS = stringPreferencesKey("in_app_notification_settings")
    }
}
