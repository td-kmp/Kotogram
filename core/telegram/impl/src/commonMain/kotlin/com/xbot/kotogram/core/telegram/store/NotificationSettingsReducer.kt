package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateScopeNotificationSettings

internal object NotificationSettingsReducer {
    fun reduce(
        state: AccountState,
        update: Update,
    ): AccountState = if (update is UpdateScopeNotificationSettings) {
        state.copy(
            scopeNotificationSettings = state.scopeNotificationSettings.putting(
                update.scope,
                update.notificationSettings,
            ),
        )
    } else {
        state
    }
}
