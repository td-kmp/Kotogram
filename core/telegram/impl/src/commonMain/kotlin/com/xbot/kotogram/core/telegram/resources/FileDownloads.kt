package com.xbot.kotogram.core.telegram.resources

import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.stateView
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.fillingDownloads
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.ExposeImplBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.xbot.tdlib.api.AuthorizationStateReady
import io.xbot.tdlib.api.DownloadedFileCounts
import io.xbot.tdlib.api.SearchFileDownloads
import io.xbot.tdlib.api.UpdateFileDownloads
import io.xbot.tdlib.client.TdClient
import kotlinx.collections.immutable.PersistentSet
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@ExposeImplBinding
@Inject
@SingleIn(AccountScope::class)
@ContributesIntoSet(AccountScope::class, binding = binding<ManagedOperation>())
class FileDownloads(
    private val client: TdClient,
    private val store: AccountStore,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
) : ManagedOperation {
    val pausedFileIds: StateFlow<PersistentSet<Int>> = store.stateView(scope) { it.files.pausedFileIds }

    val counts: StateFlow<DownloadedFileCounts?> = store.stateView(scope) { it.files.counts }

    val totals: StateFlow<UpdateFileDownloads?> = store.stateView(scope) { it.files.totals }

    override fun start() {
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
            store.update { it.copy(files = it.files.fillingDownloads(found)) }
            offset = found.nextOffset
        } while (offset.isNotEmpty() && found.files.isNotEmpty())
    }

    private companion object {
        const val PAGE = 100
    }
}
