package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.UpdateReactionNotificationSettings
import io.xbot.tdlib.api.UpdateSavedNotificationSounds
import io.xbot.tdlib.api.UpdateScopeNotificationSettings
import kotlinx.collections.immutable.toPersistentList

internal val NotificationSettingsReducer = accountReducer {
    on<UpdateScopeNotificationSettings> {
        copy(scopeNotificationSettings = scopeNotificationSettings.putting(it.scope, it.notificationSettings))
    }

    on<UpdateReactionNotificationSettings> { copy(reactionNotificationSettings = it.notificationSettings) }

    on<UpdateSavedNotificationSounds> { copy(savedNotificationSoundIds = it.notificationSoundIds.toPersistentList()) }
}
