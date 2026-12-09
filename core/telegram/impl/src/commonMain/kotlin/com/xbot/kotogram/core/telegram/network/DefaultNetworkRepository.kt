package com.xbot.kotogram.core.telegram.network

import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.stateView
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ExposeImplBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.ConnectionState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

@ExposeImplBinding
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
class DefaultNetworkRepository(
    store: AccountClient.Store,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
) : NetworkRepository {
    override val networkState: StateFlow<ConnectionState> = store.stateView(scope) { it.connectionState }
}
