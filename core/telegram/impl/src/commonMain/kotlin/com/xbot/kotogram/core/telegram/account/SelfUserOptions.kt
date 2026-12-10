package com.xbot.kotogram.core.telegram.account

import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.stateView
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

@Inject
@SingleIn(AccountScope::class)
class SelfUserOptions(
    store: AccountClient.Store,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
) {
    val userId: StateFlow<Long?> = store.stateView(scope) { state ->
        state.options.myUserId.takeIf { it != 0L }
    }

    val isPremium: StateFlow<Boolean> = store.stateView(scope) { it.options.isPremium }
}
