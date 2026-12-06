package com.xbot.kotogram.feature.chats.impl.extensions

import io.xbot.tdlib.api.ConnectionState
import io.xbot.tdlib.api.ConnectionStateReady
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.transformLatest
import kotlin.time.Duration.Companion.milliseconds

// Adapted from Telegram for iOS's ChatListController: a state that follows ready shows only after 0.3 s.
@OptIn(ExperimentalCoroutinesApi::class)
internal fun Flow<ConnectionState>.delayedAfterReady(): Flow<ConnectionState> = flow {
    var previous: ConnectionState? = null
    emitAll(
        transformLatest { state ->
            val wasReady = previous == ConnectionStateReady
            previous = state
            if (wasReady && state != ConnectionStateReady) delay(AfterReadyDelay)
            emit(state)
        },
    )
}

private val AfterReadyDelay = 300.milliseconds
