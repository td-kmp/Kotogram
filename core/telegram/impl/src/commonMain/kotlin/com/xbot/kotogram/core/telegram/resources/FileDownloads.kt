package com.xbot.kotogram.core.telegram.resources

import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.ExposeImplBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.xbot.tdlib.api.AuthorizationStateReady
import io.xbot.tdlib.api.DownloadedFileCounts
import io.xbot.tdlib.api.SearchFileDownloads
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateFileAddedToDownloads
import io.xbot.tdlib.api.UpdateFileDownload
import io.xbot.tdlib.api.UpdateFileDownloads
import io.xbot.tdlib.api.UpdateFileRemovedFromDownloads
import io.xbot.tdlib.client.TdClient
import kotlinx.collections.immutable.PersistentSet
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@ExposeImplBinding
@Inject
@SingleIn(AccountScope::class)
@ContributesIntoSet(AccountScope::class, binding = binding<ManagedOperation>())
class FileDownloads(
    private val client: TdClient,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val store: AccountStore,
) : ManagedOperation {
    val pausedFileIds: StateFlow<PersistentSet<Int>>
        field = MutableStateFlow(persistentSetOf())

    val counts: StateFlow<DownloadedFileCounts?>
        field = MutableStateFlow(null)

    val totals: StateFlow<UpdateFileDownloads?>
        field = MutableStateFlow(null)

    override fun start() {
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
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
        scope.launch {
            client.authorizationState.first { it is AuthorizationStateReady }
            restorePaused()
        }
    }

    private suspend fun restorePaused() {
        var offset = ""
        do {
            val found = client.request(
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
