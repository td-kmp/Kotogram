package com.xbot.kotogram.core.telegram.store

import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// Adapted from TelegramCore's list contexts: an entry is kept while viewed, loaded one request at a time, then dropped.
internal class ViewedEntries<K : Any, V : Any>(
    private val store: AccountStore,
    private val entries: (AccountState) -> PersistentMap<K, V>,
    private val withEntries: (AccountState, PersistentMap<K, V>) -> AccountState,
) {
    private val viewers = MutableStateFlow(persistentMapOf<K, Int>())
    private val loads = MutableStateFlow(persistentMapOf<K, Mutex>())

    val keys: Set<K> get() = entries(store.state.value).keys

    operator fun get(key: K): V? = entries(store.state.value)[key]

    fun view(
        key: K,
        onView: suspend (isFirstViewer: Boolean) -> Unit,
    ): Flow<V?> = channelFlow {
        val isFirstViewer = viewers.updateAndGet { it.putting(key, (it[key] ?: 0) + 1) }[key] == 1
        try {
            launch { loading(key) { onView(isFirstViewer) } }
            store.state.map { entries(it)[key] }.distinctUntilChanged { old, new -> old === new }.collect { send(it) }
        } finally {
            val isLastViewer = viewers.updateAndGet { all ->
                val left = (all[key] ?: 1) - 1
                if (left == 0) all.removing(key) else all.putting(key, left)
            }[key] == null
            if (isLastViewer) drop(key)
        }
    }

    suspend fun <R> loading(
        key: K,
        block: suspend () -> R,
    ): R = loads.updateAndGet { if (key in it) it else it.putting(key, Mutex()) }.getValue(key).withLock { block() }

    fun put(
        key: K,
        transform: (V?) -> V,
    ) = store.update { state ->
        val all = entries(state)
        if (key in viewers.value) withEntries(state, all.putting(key, transform(all[key]))) else state
    }

    fun edit(transform: (K, V) -> V) = store.update { state ->
        val all = entries(state)
        val edited = all.entries.fold(all) { changed, entry ->
            changed.putting(entry.key, transform(entry.key, entry.value))
        }
        if (edited === all) state else withEntries(state, edited)
    }

    private fun drop(key: K) {
        store.update { state ->
            val all = entries(state)
            if (key in viewers.value || key !in all) state else withEntries(state, all.removing(key))
        }
        loads.update { if (key in viewers.value) it else it.removing(key) }
    }
}
