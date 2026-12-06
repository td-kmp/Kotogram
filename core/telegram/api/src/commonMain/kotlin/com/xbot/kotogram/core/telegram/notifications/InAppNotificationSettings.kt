package com.xbot.kotogram.core.telegram.notifications

import kotlinx.serialization.Serializable

// Adapted from Telegram for iOS's InAppNotificationSettings: only what Kotogram reads so far.
@Serializable
data class InAppNotificationSettings(
    val displayNotificationsFromAllAccounts: Boolean = true,
)
