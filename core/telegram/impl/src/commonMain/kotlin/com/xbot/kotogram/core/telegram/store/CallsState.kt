package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Call
import io.xbot.tdlib.api.FoundMessages
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

internal data class CallsState(
    val calls: PersistentMap<Int, Call> = persistentMapOf(),
    val callMessages: PersistentMap<Boolean, FoundMessages> = persistentMapOf(),
) : StoreState()
