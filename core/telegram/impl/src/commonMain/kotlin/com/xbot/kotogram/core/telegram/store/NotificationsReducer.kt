package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.NotificationGroup
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateActiveNotifications
import io.xbot.tdlib.api.UpdateHavePendingNotifications
import io.xbot.tdlib.api.UpdateNotification
import io.xbot.tdlib.api.UpdateNotificationGroup
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.collections.immutable.toPersistentSet

internal object NotificationsReducer {
    fun reduce(
        state: AccountState,
        update: Update,
    ): AccountState = when (update) {
        is UpdateActiveNotifications -> state.copy(
            notifications = state.notifications.copy(
                groups = update.groups.associateBy { it.id }.toPersistentMap(),
                restoredNotificationIds = update.groups
                    .flatMap { group -> group.notifications.map { it.id } }
                    .toPersistentSet(),
            ),
        )

        is UpdateNotificationGroup -> state.copy(notifications = state.notifications.withGroup(update))

        is UpdateNotification -> state.copy(notifications = state.notifications.withNotification(update))

        is UpdateHavePendingNotifications -> state.copy(
            notifications = state.notifications.copy(
                havePendingNotifications = update.haveDelayedNotifications || update.haveUnreceivedNotifications,
            ),
        )

        else -> state
    }

    private fun NotificationsState.withGroup(update: UpdateNotificationGroup): NotificationsState {
        val removed = update.removedNotificationIds.toSet()
        val notifications = (
            groups[update.notificationGroupId]?.notifications.orEmpty().filterNot { it.id in removed } +
                update.addedNotifications
            ).sortedBy { it.id }
        val group = NotificationGroup(
            id = update.notificationGroupId,
            type = update.type,
            chatId = update.chatId,
            totalCount = update.totalCount,
            notifications = notifications,
        )
        return copy(
            groups = if (notifications.isEmpty()) {
                groups.removing(update.notificationGroupId)
            } else {
                groups.putting(update.notificationGroupId, group)
            },
            restoredNotificationIds = restoredNotificationIds.removingAll(removed),
        )
    }

    private fun NotificationsState.withNotification(update: UpdateNotification): NotificationsState {
        val group = groups[update.notificationGroupId] ?: return this
        val notifications = group.notifications.map {
            if (it.id == update.notification.id) update.notification else it
        }
        return copy(groups = groups.putting(group.id, group.copy(notifications = notifications)))
    }
}
