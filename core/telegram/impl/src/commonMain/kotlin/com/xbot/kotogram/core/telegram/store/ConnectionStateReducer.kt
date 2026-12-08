package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.ConnectionState
import io.xbot.tdlib.api.UpdateConnectionState

internal fun AccountState.reduceConnectionState(action: Any): AccountState {
    val reduced = connectionState.reduce(action)
    return if (reduced === connectionState) this else copy(connectionState = reduced)
}

private fun ConnectionState.reduce(action: Any): ConnectionState = when (action) {
    is UpdateConnectionState -> action.let { it.state }
    else -> this
}
