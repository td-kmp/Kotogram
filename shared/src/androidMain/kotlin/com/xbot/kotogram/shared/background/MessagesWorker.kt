package com.xbot.kotogram.shared.background

import android.content.Context
import android.content.pm.ServiceInfo
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.xbot.kotogram.core.telegram.network.BackgroundWork
import com.xbot.kotogram.core.telegram.network.SharedWakeupManager
import kotlinx.coroutines.flow.first
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

// Adapted from TelegramUI's SharedWakeupManager background-wakeup task: expedited work while messages are sent.
internal class MessagesWorker(
    context: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(context, parameters),
    KoinComponent {
    private val wakeupManager: SharedWakeupManager by inject()
    private val notifications: BackgroundNotifications by inject()

    override suspend fun doWork(): Result {
        wakeupManager.backgroundTimeBegan()
        wakeupManager.backgroundWork.first { it !is BackgroundWork.Messages }
        return Result.success()
    }

    override suspend fun getForegroundInfo() = ForegroundInfo(
        BackgroundNotifications.MESSAGES_ID,
        notifications.messages(),
        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
    )
}
