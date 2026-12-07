package com.xbot.kotogram.core.telegram.extensions

import com.xbot.kotogram.core.telegram.store.AccountState
import com.xbot.kotogram.core.telegram.store.AccountStore
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.MessageSenderUser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal val AccountStore.me: MessageSender?
    get() = state.value.options.myUserId.takeIf { it != 0L }?.let { MessageSenderUser(userId = it) }

internal fun <T> AccountStore.view(read: (AccountState) -> T): Flow<T> =
    state.map(read).distinctUntilChanged { old, new -> old === new }

internal fun <T> AccountStore.stateView(
    scope: CoroutineScope,
    read: (AccountState) -> T,
): StateFlow<T> = view(read).stateIn(scope, SharingStarted.Eagerly, read(state.value))

// Workaround: TDLib answers some requests without an update, so what the store lacks is asked for before it is viewed.
internal fun <T : Any> AccountStore.askedView(
    read: (AccountState) -> T?,
    ask: suspend () -> Unit,
): Flow<T?> = flow {
    if (read(state.value) == null) ask()
    emitAll(view(read))
}

internal fun <T> AccountStore.refreshedView(
    read: (AccountState) -> T,
    refresh: suspend () -> Unit,
): Flow<T> = channelFlow {
    launch { refresh() }
    state.map(read).distinctUntilChanged().collect { send(it) }
}
