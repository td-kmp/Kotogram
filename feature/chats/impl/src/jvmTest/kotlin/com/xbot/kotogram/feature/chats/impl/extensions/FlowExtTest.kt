package com.xbot.kotogram.feature.chats.impl.extensions

import io.xbot.tdlib.api.ConnectionState
import io.xbot.tdlib.api.ConnectionStateConnecting
import io.xbot.tdlib.api.ConnectionStateReady
import io.xbot.tdlib.api.ConnectionStateUpdating
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class FlowExtTest {
    @Test
    fun aStateAfterReadyShowsAfterTheDelay() = runTest {
        val (states, shown) = delayed()

        states.emit(ConnectionStateReady)
        states.emit(ConnectionStateUpdating)
        advanceTimeBy(299)
        runCurrent()
        assertEquals([ConnectionStateReady], shown)

        advanceTimeBy(2)
        runCurrent()
        assertEquals([ConnectionStateReady, ConnectionStateUpdating], shown)
    }

    @Test
    fun aStateGoneWithinTheDelayNeverShows() = runTest {
        val (states, shown) = delayed()

        states.emit(ConnectionStateReady)
        states.emit(ConnectionStateUpdating)
        advanceTimeBy(100)
        states.emit(ConnectionStateReady)
        advanceTimeBy(1000)
        runCurrent()

        assertEquals([ConnectionStateReady, ConnectionStateReady], shown)
    }

    @Test
    fun aStateAfterAnotherThanReadyShowsAtOnce() = runTest {
        val (states, shown) = delayed()

        states.emit(ConnectionStateConnecting)
        states.emit(ConnectionStateUpdating)
        runCurrent()

        assertEquals([ConnectionStateConnecting, ConnectionStateUpdating], shown)
    }

    private fun TestScope.delayed(): Delayed {
        val states = MutableSharedFlow<ConnectionState>(extraBufferCapacity = 8)
        val shown = mutableListOf<ConnectionState>()
        backgroundScope.launch { states.delayedAfterReady().collect { shown += it } }
        runCurrent()
        return Delayed(states, shown)
    }

    private data class Delayed(
        val states: MutableSharedFlow<ConnectionState>,
        val shown: List<ConnectionState>,
    )
}
