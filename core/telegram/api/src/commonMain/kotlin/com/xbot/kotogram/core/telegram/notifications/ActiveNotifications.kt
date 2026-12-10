package com.xbot.kotogram.core.telegram.notifications

import io.xbot.tdlib.api.NotificationGroup

// Workaround: a plain class, as StateFlow compares with equals and the DTOs' generated one is deep.
class ActiveNotifications(
    val groups: List<NotificationGroup> = [],
    val restoredNotificationIds: Set<Int> = [],
)
