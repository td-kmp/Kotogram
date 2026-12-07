package com.xbot.kotogram.core.telegram.account

import com.xbot.kotogram.core.telegram.extensions.stateView
import com.xbot.kotogram.core.telegram.store.AccountStore
import kotlinx.coroutines.flow.StateFlow

internal class SelfUserOptions(
    store: AccountStore,
    instance: TdlibInstance,
) {
    val userId: StateFlow<Long?> = store.stateView(instance.scope) { state ->
        state.options.myUserId.takeIf { it != 0L }
    }

    val isPremium: StateFlow<Boolean> = store.stateView(instance.scope) { it.options.isPremium }
}
