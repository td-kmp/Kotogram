package com.xbot.kotogram.core.telegram.network

import com.xbot.kotogram.core.telegram.account.TdlibInstance
import com.xbot.kotogram.core.telegram.extensions.stateView
import com.xbot.kotogram.core.telegram.store.AccountStore
import io.xbot.tdlib.api.ConnectionState
import kotlinx.coroutines.flow.StateFlow

internal class DefaultNetworkRepository(
    store: AccountStore,
    instance: TdlibInstance,
) : NetworkRepository {
    override val networkState: StateFlow<ConnectionState> = store.stateView(instance.scope) { it.connectionState }
}
