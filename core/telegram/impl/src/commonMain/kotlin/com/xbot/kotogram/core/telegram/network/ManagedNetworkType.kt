package com.xbot.kotogram.core.telegram.network

import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.account.AccountRecordId
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.xbot.tdlib.api.ConnectionStateReady
import io.xbot.tdlib.api.NetworkType
import io.xbot.tdlib.api.SetNetworkType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

// Adapted from Telegram X's TdlibManager: setNetworkType for every instance, again at the front or in background time.
@Inject
@SingleIn(AccountScope::class)
@ContributesIntoSet(AccountScope::class, binding = binding<ManagedOperation>())
class ManagedNetworkType(
    private val client: AccountClient,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val accountId: AccountRecordId,
    private val networkTypeManager: NetworkTypeManager,
    private val wakeupManager: DefaultSharedWakeupManager,
    private val networkRepository: DefaultNetworkRepository,
) : ManagedOperation {
    override fun start() {
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            networkTypeManager.networkType.collect { send(it) }
        }
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            merge(wakeupManager.enteredForeground, wakeupManager.backgroundTimeStarted).collect {
                val type = networkTypeManager.networkType.replayCache.lastOrNull()
                if (type != null && networkRepository.networkState.value != ConnectionStateReady) send(type)
            }
        }
    }

    // Workaround: TDLib answers it only after setTdlibParameters, so it is queued in order, not awaited.
    private fun send(type: NetworkType) {
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            client.request(SetNetworkType(type)).onLeft {
                Logger.e { "The network type wasn't set for account ${accountId.value}: $it" }
            }
        }
    }
}
