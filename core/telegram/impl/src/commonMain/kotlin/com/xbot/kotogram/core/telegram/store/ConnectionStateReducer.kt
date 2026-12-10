package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.ConnectionState
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateConnectionState

internal fun AccountState.reduceConnectionState(update: Update): AccountState {
    val reduced = connectionState.reduce(update)
    return if (reduced === connectionState) this else copy(connectionState = reduced)
}

private fun ConnectionState.reduce(update: Update): ConnectionState = when (update) {
    is UpdateConnectionState -> update.let { it.state }
    else -> this
}
