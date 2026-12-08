package com.xbot.kotogram.shared.background

import android.content.Context
import android.content.pm.ServiceInfo
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.xbot.kotogram.core.telegram.network.BackgroundWork
import com.xbot.kotogram.core.telegram.network.SharedWakeupManager
import com.xbot.kotogram.shared.extensions.appGraph
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.takeWhile
import kotlin.time.Duration.Companion.seconds

// Adapted from Android's user-initiated data transfer guide: WorkManager's foreground worker below Android 14.
internal class TransferWorker(
    context: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(context, parameters) {
    private val wakeupManager: SharedWakeupManager by lazy { applicationContext.appGraph.sharedWakeupManager }
    private val notifications: BackgroundNotifications by lazy { applicationContext.appGraph.backgroundNotifications }

    override suspend fun doWork(): Result {
        val work = wakeupManager.backgroundWork.value as? BackgroundWork.Transfers ?: return Result.success()
        setForeground(foregroundInfo(work))
        wakeupManager.backgroundTimeBegan()
        wakeupManager.backgroundWork
            .takeWhile { it is BackgroundWork.Transfers }
            .filterIsInstance<BackgroundWork.Transfers>()
            .conflate()
            .collect {
                setForeground(foregroundInfo(it))
                delay(1.seconds)
            }
        return Result.success()
    }

    private suspend fun foregroundInfo(work: BackgroundWork.Transfers) = ForegroundInfo(
        BackgroundNotifications.TRANSFERS_ID,
        notifications.transfers(work),
        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
    )
}
