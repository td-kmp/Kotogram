package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateReactionNotificationSettings
import io.xbot.tdlib.api.UpdateSavedNotificationSounds
import io.xbot.tdlib.api.UpdateScopeNotificationSettings
import kotlinx.collections.immutable.toPersistentList

internal object NotificationSettingsReducer : AccountReducer {
    override fun reduce(
        state: AccountState,
        update: Update,
    ): AccountState = when (update) {
        is UpdateScopeNotificationSettings -> state.copy(
            scopeNotificationSettings = state.scopeNotificationSettings.putting(
                update.scope,
                update.notificationSettings,
            ),
        )

        is UpdateReactionNotificationSettings -> state.copy(reactionNotificationSettings = update.notificationSettings)

        is UpdateSavedNotificationSounds -> state.copy(
            savedNotificationSoundIds = update.notificationSoundIds.toPersistentList(),
        )

        else -> state
    }
}
