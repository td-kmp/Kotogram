package com.xbot.kotogram.core.telegram.extensions

import com.xbot.kotogram.core.telegram.store.AccountState
import com.xbot.kotogram.core.telegram.store.AccountStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

internal fun <T> AccountStore.refreshedView(
    read: (AccountState) -> T,
    refresh: suspend () -> Unit,
): Flow<T> = channelFlow {
    launch { refresh() }
    state.map(read).distinctUntilChanged().collect { send(it) }
}
