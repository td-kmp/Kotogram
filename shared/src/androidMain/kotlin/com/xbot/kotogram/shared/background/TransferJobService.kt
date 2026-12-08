package com.xbot.kotogram.shared.background

import android.app.job.JobParameters
import android.app.job.JobService
import android.os.Build
import androidx.annotation.RequiresApi
import com.xbot.kotogram.core.telegram.network.BackgroundWork
import com.xbot.kotogram.core.telegram.network.SharedWakeupManager
import com.xbot.kotogram.shared.extensions.appGraph
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

// Adapted from Android's user-initiated data transfer guide, standing for iOS's continued processing task.
@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
internal class TransferJobService : JobService() {
    private val wakeupManager: SharedWakeupManager by lazy { applicationContext.appGraph.sharedWakeupManager }
    private val notifications: BackgroundNotifications by lazy { applicationContext.appGraph.backgroundNotifications }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var transfer: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        transfer = scope.launch {
            wakeupManager.backgroundWork
                .takeWhile { it is BackgroundWork.Transfers }
                .filterIsInstance<BackgroundWork.Transfers>()
                .conflate()
                .collect {
                    show(params, it)
                    delay(UPDATE_PERIOD)
                }
            jobFinished(params, false)
        }
        (wakeupManager.backgroundWork.value as? BackgroundWork.Transfers)?.let { scope.launch { show(params, it) } }
        wakeupManager.backgroundTimeBegan()
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        transfer?.cancel()
        return true
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private suspend fun show(
        params: JobParameters,
        work: BackgroundWork.Transfers,
    ) = setNotification(
        params,
        BackgroundNotifications.TRANSFERS_ID,
        notifications.transfers(work),
        JOB_END_NOTIFICATION_POLICY_REMOVE,
    )

    private companion object {
        val UPDATE_PERIOD = 1.seconds
    }
}
