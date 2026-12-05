package com.xbot.kotogram.core.telegram.network

import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.account.TdlibInstance
import com.xbot.kotogram.core.telegram.extensions.request
import io.xbot.tdlib.api.ConnectionStateReady
import io.xbot.tdlib.api.NetworkType
import io.xbot.tdlib.api.SetNetworkType
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

// Adapted from Telegram X's TdlibManager: setNetworkType for every instance, and again at the front if it isn't ready.
internal class ManagedNetworkType(
    private val networkTypeManager: NetworkTypeManager,
    private val wakeupManager: SharedWakeupManager,
    private val networkRepository: DefaultNetworkRepository,
) : ManagedOperation {
    override fun start(instance: TdlibInstance) {
        instance.scope.launch(start = CoroutineStart.UNDISPATCHED) {
            networkTypeManager.networkType.collect { send(instance, it) }
        }
        instance.scope.launch(start = CoroutineStart.UNDISPATCHED) {
            wakeupManager.enteredForeground.collect {
                val type = networkTypeManager.networkType.replayCache.lastOrNull()
                if (type != null && networkRepository.networkState.value != ConnectionStateReady) send(instance, type)
            }
        }
    }

    // Workaround: TDLib answers it only after setTdlibParameters, so it is queued in order, not awaited.
    private fun send(
        instance: TdlibInstance,
        type: NetworkType,
    ) {
        instance.scope.launch(start = CoroutineStart.UNDISPATCHED) {
            instance.client.request(SetNetworkType(type)).onLeft {
                Logger.e { "The network type wasn't set for account ${instance.id.value}: $it" }
            }
        }
    }
}
