package com.xbot.kotogram.core.telegram.notifications

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import kotlinx.coroutines.flow.StateFlow

interface NotificationRepository {
    val activeNotifications: StateFlow<ActiveNotifications>

    suspend fun removeNotification(
        notificationGroupId: Int,
        notificationId: Int,
    ): Either<TelegramError, Unit>

    suspend fun removeNotificationGroup(
        notificationGroupId: Int,
        maxNotificationId: Int,
    ): Either<TelegramError, Unit>
}
