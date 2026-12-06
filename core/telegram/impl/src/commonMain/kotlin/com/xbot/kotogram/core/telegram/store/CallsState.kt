package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Call
import io.xbot.tdlib.api.FoundMessages
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

internal class CallsState(
    val calls: PersistentMap<Int, Call> = persistentMapOf(),
    val callMessages: PersistentMap<Boolean, FoundMessages> = persistentMapOf(),
) {
    fun copy(
        calls: PersistentMap<Int, Call> = this.calls,
        callMessages: PersistentMap<Boolean, FoundMessages> = this.callMessages,
    ) = CallsState(calls, callMessages)
}
