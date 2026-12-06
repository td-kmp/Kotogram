package com.xbot.kotogram.core.telegram.notifications

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError

interface PushNotificationRepository {
    suspend fun processPushNotification(payload: String): Either<TelegramError, Unit>
}
