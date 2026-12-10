package com.xbot.kotogram.core.telegram.network

import com.xbot.kotogram.core.telegram.account.AccountRecordId
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.messages.PendingMessages
import com.xbot.kotogram.core.telegram.resources.FileDownloads
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Adapted from TelegramUI's SharedWakeupManager, which reads every account's important tasks.
@Inject
@SingleIn(AccountScope::class)
@ContributesIntoSet(AccountScope::class, binding = binding<ManagedOperation>())
class ManagedAccountTasks(
    private val client: AccountClient,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val accountId: AccountRecordId,
    private val wakeupManager: DefaultSharedWakeupManager,
    private val pendingMessages: PendingMessages,
    private val downloads: FileDownloads,
) : ManagedOperation {
    override fun start() {
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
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
                }.collect { wakeupManager.update(accountId, client, it) }
            } finally {
                withContext(NonCancellable) { wakeupManager.remove(accountId) }
            }
        }
    }
}
