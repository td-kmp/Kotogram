package com.xbot.kotogram.shared.background

import android.content.Context
import android.content.pm.ServiceInfo
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.xbot.kotogram.core.telegram.network.BackgroundWork
import com.xbot.kotogram.core.telegram.network.SharedWakeupManager
import com.xbot.kotogram.shared.extensions.appGraph
import kotlinx.coroutines.flow.first

// Adapted from TelegramUI's SharedWakeupManager background-wakeup task: expedited work while messages are sent.
internal class MessagesWorker(
    context: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(context, parameters) {
    private val wakeupManager: SharedWakeupManager by lazy { applicationContext.appGraph.sharedWakeupManager }
    private val notifications: BackgroundNotifications by lazy { applicationContext.appGraph.backgroundNotifications }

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
