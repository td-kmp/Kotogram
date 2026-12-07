package com.xbot.kotogram.core.telegram.resources

import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.account.TdlibInstance
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import io.xbot.tdlib.api.AuthorizationStateReady
import io.xbot.tdlib.api.DownloadedFileCounts
import io.xbot.tdlib.api.SearchFileDownloads
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateFileAddedToDownloads
import io.xbot.tdlib.api.UpdateFileDownload
import io.xbot.tdlib.api.UpdateFileDownloads
import io.xbot.tdlib.api.UpdateFileRemovedFromDownloads
import kotlinx.collections.immutable.PersistentSet
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class FileDownloads(
    private val store: AccountStore,
) : ManagedOperation {
    val pausedFileIds: StateFlow<PersistentSet<Int>>
        field = MutableStateFlow(persistentSetOf())

    val counts: StateFlow<DownloadedFileCounts?>
        field = MutableStateFlow(null)

    val totals: StateFlow<UpdateFileDownloads?>
        field = MutableStateFlow(null)

    override fun start(instance: TdlibInstance) {
        instance.scope.launch(start = CoroutineStart.UNDISPATCHED) {
            store.actionsOf<Update>().collect { update ->
                when (update) {
                    is UpdateFileAddedToDownloads -> {
                        pausing(update.fileDownload.fileId, update.fileDownload.isPaused)
                        counts.value = update.counts
                    }

                    is UpdateFileDownload -> {
                        pausing(update.fileId, update.isPaused)
                        counts.value = update.counts
                    }

                    is UpdateFileRemovedFromDownloads -> {
                        pausing(update.fileId, isPaused = false)
                        counts.value = update.counts
                    }

                    is UpdateFileDownloads -> totals.value = update

                    else -> Unit
                }
            }
        }
        instance.scope.launch {
            instance.authorizationState.first { it is AuthorizationStateReady }
            restorePaused(instance)
        }
    }

    private suspend fun restorePaused(instance: TdlibInstance) {
        var offset = ""
        do {
            val found = instance.client.request(
                SearchFileDownloads(
                    query = "",
                    onlyActive = true,
                    onlyCompleted = false,
                    offset = offset,
                    limit = PAGE,
                ),
            ).getOrNull() ?: return
            found.files.forEach { pausing(it.fileId, it.isPaused) }
            if (counts.value == null) counts.value = found.totalCounts
            offset = found.nextOffset
        } while (offset.isNotEmpty() && found.files.isNotEmpty())
    }

    private fun pausing(
        fileId: Int,
        isPaused: Boolean,
    ) = pausedFileIds.update { if (isPaused) it.adding(fileId) else it.removing(fileId) }

    private companion object {
        const val PAGE = 100
    }
}
