package com.xbot.kotogram.core.telegram.notifications

import kotlinx.coroutines.flow.StateFlow

interface InAppNotificationSettingsRepository {
    val inAppNotificationSettings: StateFlow<InAppNotificationSettings>

    suspend fun updateInAppNotificationSettings(transform: (InAppNotificationSettings) -> InAppNotificationSettings)
}
