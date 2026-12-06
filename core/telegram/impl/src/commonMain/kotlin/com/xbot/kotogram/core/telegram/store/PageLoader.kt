package com.xbot.kotogram.core.telegram.store

import arrow.core.Either
import arrow.core.right
import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.TelegramError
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

// Adapted from TelegramCore's ProfileGiftsContext: TDLib's pages with a next offset, kept whole as TDLib gives them.
internal class PageLoader<K : Any, P : Any>(
    private val store: AccountStore,
    private val pages: (AccountState) -> PersistentMap<K, P>,
    private val withPages: (AccountState, PersistentMap<K, P>) -> AccountState,
    private val nextOffset: (P) -> String,
    private val appending: (P, P) -> P,
    private val page: suspend (key: K, offset: String) -> Either<TelegramError, P>,
) {
    private val loading = Mutex()
    private val viewers = MutableStateFlow(persistentMapOf<K, Int>())

    fun view(key: K): Flow<P?> = channelFlow {
        val isFirstViewer = viewers.updateAndGet { it.putting(key, (it[key] ?: 0) + 1) }[key] == 1
        try {
            if (isFirstViewer) launch { refresh(key) }
            store.state.map { pages(it)[key] }.distinctUntilChanged { old, new -> old === new }.collect { send(it) }
        } finally {
            val isLastViewer = viewers.updateAndGet { all ->
                val left = (all[key] ?: 1) - 1
                if (left == 0) all.removing(key) else all.putting(key, left)
            }[key] == null
            if (isLastViewer) drop(key)
        }
    }

    suspend fun loadMore(key: K): Either<TelegramError, Boolean> = loading.withLock {
        val loaded = pages(store.state.value)[key]
        val offset = loaded?.let(nextOffset).orEmpty()
        if (loaded != null && offset.isEmpty()) return@withLock false.right()
        page(key, offset).map { next ->
            store.update { state -> put(state, key, pages(state)[key]?.let { appending(it, next) } ?: next) }
            nextOffset(next).isNotEmpty()
        }
    }

    fun edit(transform: (K, P) -> P) = store.update { state ->
        var all = pages(state)
        for ((key, value) in pages(state)) all = all.putting(key, transform(key, value))
        withPages(state, all)
    }

    suspend fun refreshFirstPage(
        key: K,
        merging: (P, P) -> P,
    ) = loading.withLock {
        page(key, "").onRight { first ->
            store.update { state -> put(state, key, pages(state)[key]?.let { merging(it, first) } ?: first) }
        }.onLeft { Logger.e { "A list wasn't loaded: $it" } }
    }

    suspend fun refresh(predicate: (K) -> Boolean) {
        for (key in pages(store.state.value).keys.filter(predicate)) refresh(key)
    }

    private suspend fun refresh(key: K) = loading.withLock {
        page(key, "").onRight { first -> store.update { put(it, key, first) } }
            .onLeft { Logger.e { "A list wasn't loaded: $it" } }
    }

    private fun put(
        state: AccountState,
        key: K,
        value: P,
    ): AccountState = withPages(state, pages(state).putting(key, value))

    // Adapted from TelegramCore's contexts, which go with the last screen holding them: a list nobody views is dropped.
    private fun drop(key: K) = store.update { state ->
        if (key in viewers.value) state else withPages(state, pages(state).removing(key))
    }
}
