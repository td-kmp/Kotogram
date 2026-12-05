package com.xbot.kotogram.feature.connection.data.store

import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.account.TdlibInstance
import io.xbot.tdlib.api.ConnectionState
import io.xbot.tdlib.api.UpdateConnectionState
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

internal class ConnectionStore : ManagedOperation {
    val state: StateFlow<ConnectionState?>
        field = MutableStateFlow<ConnectionState?>(null)

    override fun start(instance: TdlibInstance) {
        instance.scope.launch(start = CoroutineStart.UNDISPATCHED) {
            instance.client.updatesOf<UpdateConnectionState>().collect { state.value = it.state }
        }
    }
}
