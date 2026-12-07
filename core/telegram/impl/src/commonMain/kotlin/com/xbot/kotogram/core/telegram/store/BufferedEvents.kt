package com.xbot.kotogram.core.telegram.store

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlin.reflect.KClass
import kotlin.reflect.safeCast

// Adapted from kotlinx.coroutines' Channel.receiveAsFlow: an event no one collects yet waits, and each goes to one collector.
internal class BufferedEvents<A : Any, T>(
    private val type: KClass<A>,
    private val event: (A) -> T?,
) {
    private val channel = Channel<T>(CAPACITY, BufferOverflow.DROP_OLDEST)

    val events: Flow<T> = channel.receiveAsFlow()

    fun follow(
        store: AccountStore,
        scope: CoroutineScope,
    ) {
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            store.changes.collect { change -> type.safeCast(change.action)?.let(event)?.let(channel::trySend) }
        }
    }

    private companion object {
        const val CAPACITY = 64
    }
}

internal inline fun <reified A : Any, T> bufferedEvents(noinline event: (A) -> T?) = BufferedEvents(A::class, event)
