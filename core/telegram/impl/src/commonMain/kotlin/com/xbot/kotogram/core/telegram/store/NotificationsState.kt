package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.NotificationGroup
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.PersistentSet
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf

internal class NotificationsState(
    val groups: PersistentMap<Int, NotificationGroup> = persistentMapOf(),
    val restoredNotificationIds: PersistentSet<Int> = persistentSetOf(),
    val havePendingNotifications: Boolean = false,
) {
    fun copy(
        groups: PersistentMap<Int, NotificationGroup> = this.groups,
        restoredNotificationIds: PersistentSet<Int> = this.restoredNotificationIds,
        havePendingNotifications: Boolean = this.havePendingNotifications,
    ) = NotificationsState(groups, restoredNotificationIds, havePendingNotifications)
}
