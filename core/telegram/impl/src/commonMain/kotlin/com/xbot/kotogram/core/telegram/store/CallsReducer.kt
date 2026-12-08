package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.UpdateCall

internal fun AccountState.reduceCalls(action: Any): AccountState {
    val reduced = calls.reduce(action)
    return if (reduced === calls) this else copy(calls = reduced)
}

private fun CallsState.reduce(action: Any): CallsState = when (action) {
    is UpdateCall -> action.let { copy(calls = calls.putting(it.call.id, it.call)) }
    else -> this
}
