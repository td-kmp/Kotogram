package com.xbot.kotogram.core.telegram.network

import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.account.TdlibInstance
import io.xbot.tdlib.api.ConnectionState
import io.xbot.tdlib.api.ConnectionStateConnecting
import io.xbot.tdlib.api.UpdateConnectionState
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

internal class DefaultNetworkRepository :
    NetworkRepository,
    ManagedOperation {
    override val networkState: StateFlow<ConnectionState>
        field = MutableStateFlow<ConnectionState>(ConnectionStateConnecting)

    override fun start(instance: TdlibInstance) {
        instance.scope.launch(start = CoroutineStart.UNDISPATCHED) {
            instance.client.updatesOf<UpdateConnectionState>().collect { networkState.value = it.state }
        }
    }
}
