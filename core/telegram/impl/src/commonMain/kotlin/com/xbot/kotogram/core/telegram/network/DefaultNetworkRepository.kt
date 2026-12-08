package com.xbot.kotogram.core.telegram.network

import com.xbot.kotogram.core.telegram.account.TdlibInstance
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.stateView
import com.xbot.kotogram.core.telegram.store.AccountStore
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.ConnectionState
import kotlinx.coroutines.flow.StateFlow

@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultNetworkRepository(
    store: AccountStore,
    instance: TdlibInstance,
) : NetworkRepository {
    override val networkState: StateFlow<ConnectionState> = store.stateView(instance.scope) { it.connectionState }
}
