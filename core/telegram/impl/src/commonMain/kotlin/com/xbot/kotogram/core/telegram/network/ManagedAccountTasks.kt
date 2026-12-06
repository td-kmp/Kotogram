package com.xbot.kotogram.core.telegram.network

import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.account.TdlibInstance
import com.xbot.kotogram.core.telegram.messages.PendingMessages
import com.xbot.kotogram.core.telegram.resources.FileDownloads
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Adapted from TelegramUI's SharedWakeupManager, which reads every account's important tasks.
internal class ManagedAccountTasks(
    private val wakeupManager: DefaultSharedWakeupManager,
    private val pendingMessages: PendingMessages,
    private val downloads: FileDownloads,
) : ManagedOperation {
    override fun start(instance: TdlibInstance) {
        instance.scope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                combine(
                    pendingMessages.pendingMessageCount,
                    pendingMessages.pendingMediaUploads,
                    downloads.counts,
                    downloads.totals,
                ) { count, uploads, counts, totals ->
                    AccountTasks(
                        pendingMessageCount = count.values.sum(),
                        pendingMediaUploads = uploads,
                        activeDownloadCount = counts?.let { it.activeCount - it.pausedCount } ?: 0,
                        downloadedSize = totals?.downloadedSize ?: 0,
                        downloadTotalSize = totals?.totalSize ?: 0,
                    )
                }.collect { wakeupManager.update(instance.id, instance.client, it) }
            } finally {
                withContext(NonCancellable) { wakeupManager.remove(instance.id) }
            }
        }
    }
}
