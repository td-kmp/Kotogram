package com.xbot.kotogram.shared.background

import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.localization.LocalizationRepository
import com.xbot.kotogram.core.telegram.network.BackgroundWork
import com.xbot.kotogram.core.telegram.network.SharedWakeupManager
import com.xbot.kotogram.shared.extensions.localization
import com.xbot.kotogram.shared.extensions.percent
import com.xbot.kotogram.shared.extensions.title
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.cValue
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.launch
import platform.BackgroundTasks.BGContinuedProcessingTask
import platform.BackgroundTasks.BGContinuedProcessingTaskRequest
import platform.BackgroundTasks.BGContinuedProcessingTaskRequestSubmissionStrategy
import platform.BackgroundTasks.BGTaskScheduler
import platform.Foundation.NSBundle
import platform.Foundation.NSError
import platform.Foundation.NSOperatingSystemVersion
import platform.Foundation.NSProcessInfo
import platform.UIKit.UIApplication
import platform.UIKit.UIBackgroundTaskIdentifier
import platform.UIKit.UIBackgroundTaskInvalid
import kotlin.time.Duration.Companion.seconds

// Adapted from TelegramUI's SharedWakeupManager: beginBackgroundTask for any work, a continued task for transfers on iOS 26.
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
@Inject
@SingleIn(AppScope::class)
class IosBackgroundTasks(
    @ForScope(AppScope::class) private val appScope: CoroutineScope,
    private val wakeupManager: SharedWakeupManager,
    private val localizations: LocalizationRepository,
) {
    private var backgroundTask: UIBackgroundTaskIdentifier = UIBackgroundTaskInvalid
    private var transferTask: String? = null
    private var nextTransferTask = 0

    init {
        appScope.launch(Dispatchers.Main) {
            wakeupManager.backgroundWork.distinctUntilChangedBy { it::class }.collect { work ->
                if (work is BackgroundWork.Transfers && transferTask == null) submitTransfers(work)
                val isUncovered = work is BackgroundWork.Transfers && transferTask == null
                if (work is BackgroundWork.Messages || isUncovered) beginBackgroundTask() else endBackgroundTask()
            }
        }
    }

    private fun beginBackgroundTask() {
        if (backgroundTask != UIBackgroundTaskInvalid) return
        backgroundTask = UIApplication.sharedApplication.beginBackgroundTaskWithName("background-wakeup") {
            endBackgroundTask()
        }
        wakeupManager.backgroundTimeBegan()
    }

    private fun endBackgroundTask() {
        if (backgroundTask == UIBackgroundTaskInvalid) return
        UIApplication.sharedApplication.endBackgroundTask(backgroundTask)
        backgroundTask = UIBackgroundTaskInvalid
    }

    private suspend fun submitTransfers(work: BackgroundWork.Transfers) {
        val supported = NSProcessInfo.processInfo.isOperatingSystemAtLeastVersion(
            cValue<NSOperatingSystemVersion> { majorVersion = CONTINUED_TASKS_IOS.toLong() },
        )
        if (!supported) return
        val identifier = "${NSBundle.mainBundle.bundleIdentifier}.transfers.${nextTransferTask++}"
        BGTaskScheduler.sharedScheduler.registerForTaskWithIdentifier(identifier, usingQueue = null) { task ->
            if (task is BGContinuedProcessingTask) appScope.launch(Dispatchers.Main) { run(task) }
        }
        val request = BGContinuedProcessingTaskRequest(identifier, work.title(localizations.localization), work.percent)
        request.strategy =
            BGContinuedProcessingTaskRequestSubmissionStrategy.BGContinuedProcessingTaskRequestSubmissionStrategyFail
        memScoped {
            val error = alloc<ObjCObjectVar<NSError?>>()
            if (BGTaskScheduler.sharedScheduler.submitTaskRequest(request, error.ptr)) {
                transferTask = identifier
            } else {
                Logger.w { "The transfer task wasn't submitted: ${error.value?.localizedDescription}" }
            }
        }
    }

    private suspend fun run(task: BGContinuedProcessingTask) {
        var isFinished = false
        task.expirationHandler = {
            appScope.launch(Dispatchers.Main) {
                if (!isFinished) {
                    isFinished = true
                    transferTask = null
                    task.setTaskCompletedWithSuccess(false)
                    wakeupManager.cancelTransfers()
                }
            }
        }
        wakeupManager.backgroundTimeBegan()
        task.progress.totalUnitCount = PROGRESS_MAX
        wakeupManager.backgroundWork
            .takeWhile { it is BackgroundWork.Transfers && !isFinished }
            .filterIsInstance<BackgroundWork.Transfers>()
            .conflate()
            .collect { work ->
                task.progress.completedUnitCount = (work.progress * PROGRESS_MAX).toLong()
                task.updateTitle(work.title(localizations.localization), subtitle = work.percent)
                delay(UPDATE_PERIOD)
            }
        if (!isFinished) {
            isFinished = true
            transferTask = null
            task.setTaskCompletedWithSuccess(true)
        }
    }

    private companion object {
        const val CONTINUED_TASKS_IOS = 26
        const val PROGRESS_MAX = 1000L
        val UPDATE_PERIOD = 1.seconds
    }
}
