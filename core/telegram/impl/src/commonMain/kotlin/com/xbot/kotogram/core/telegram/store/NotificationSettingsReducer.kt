package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.UpdateReactionNotificationSettings
import io.xbot.tdlib.api.UpdateSavedNotificationSounds
import io.xbot.tdlib.api.UpdateScopeNotificationSettings
import kotlinx.collections.immutable.toPersistentList

internal fun AccountState.reduceNotificationSettings(action: Any): AccountState = when (action) {
    is UpdateScopeNotificationSettings -> action.let {
        copy(scopeNotificationSettings = scopeNotificationSettings.putting(it.scope, it.notificationSettings))
    }

    is UpdateReactionNotificationSettings -> action.let { copy(reactionNotificationSettings = it.notificationSettings) }

    is UpdateSavedNotificationSounds -> action.let {
        copy(savedNotificationSoundIds = it.notificationSoundIds.toPersistentList())
    }

    else -> this
}
