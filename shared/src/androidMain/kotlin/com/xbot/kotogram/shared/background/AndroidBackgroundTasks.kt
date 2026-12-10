package com.xbot.kotogram.shared.background

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.os.Build
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.network.BackgroundWork
import com.xbot.kotogram.core.telegram.network.SharedWakeupManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch

// Adapted from TelegramUI's SharedWakeupManager: a user-initiated job for transfers, expedited work for messages.
@Inject
@SingleIn(AppScope::class)
class AndroidBackgroundTasks(
    private val context: Context,
    @ForScope(AppScope::class) appScope: CoroutineScope,
    wakeupManager: SharedWakeupManager,
) {
    init {
        appScope.launch {
            wakeupManager.backgroundWork.distinctUntilChangedBy { it::class }.collect { work ->
                when (work) {
                    is BackgroundWork.Transfers -> startTransfers()
                    is BackgroundWork.Messages -> startMessages()
                    BackgroundWork.None -> Unit
                }
            }
        }
    }

    private fun startTransfers() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val scheduler = context.getSystemService(JobScheduler::class.java)
            if (scheduler.getPendingJob(TRANSFER_JOB) != null) return
            val job = JobInfo.Builder(TRANSFER_JOB, ComponentName(context, TransferJobService::class.java))
                .setUserInitiated(true)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .build()
            if (scheduler.schedule(job) != JobScheduler.RESULT_SUCCESS) Logger.w { "The transfer job wasn't scheduled" }
        } else {
            val request = OneTimeWorkRequestBuilder<TransferWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(TRANSFERS, ExistingWorkPolicy.KEEP, request)
        }
    }

    private fun startMessages() {
        val request = OneTimeWorkRequestBuilder<MessagesWorker>()
            .setExpedited(OutOfQuotaPolicy.DROP_WORK_REQUEST)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(MESSAGES, ExistingWorkPolicy.KEEP, request)
    }

    private companion object {
        const val TRANSFER_JOB = 0x7470
        const val TRANSFERS = "transfers"
        const val MESSAGES = "messages"
    }
}
