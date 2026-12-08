package com.xbot.kotogram.core.telegram.extensions

import com.xbot.kotogram.core.telegram.store.CallsState

internal fun CallsState.reloadingCallMessages(): CallsState =
    if (callMessages.isEmpty()) this else copy(callMessages = callMessages.editing { _, slot -> slot.reloading() })
