package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateReactionNotificationSettings
import io.xbot.tdlib.api.UpdateSavedNotificationSounds
import io.xbot.tdlib.api.UpdateScopeNotificationSettings
import kotlinx.collections.immutable.toPersistentList

internal fun AccountState.reduceNotificationSettings(update: Update): AccountState = when (update) {
    is UpdateScopeNotificationSettings -> update.let {
        copy(scopeNotificationSettings = scopeNotificationSettings.putting(it.scope, it.notificationSettings))
    }

    is UpdateReactionNotificationSettings -> update.let { copy(reactionNotificationSettings = it.notificationSettings) }

    is UpdateSavedNotificationSounds -> update.let {
        copy(savedNotificationSoundIds = it.notificationSoundIds.toPersistentList())
    }

    else -> this
}
