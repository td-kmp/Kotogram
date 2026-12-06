package com.xbot.kotogram.core.telegram.store

import arrow.core.Either
import arrow.core.right
import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.PagedList
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.withPage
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

// Adapted from TelegramCore's PeerInvitationImportersContext: an unopened list reloads its first page, then loads more.
internal class PagedListLoader<K : Any, T : Any>(
    private val store: AccountStore,
    private val lists: (AccountState) -> PersistentMap<K, PagedList<T>>,
    private val withLists: (AccountState, PersistentMap<K, PagedList<T>>) -> AccountState,
    private val id: (T) -> Any,
    private val page: suspend (key: K, loaded: List<T>) -> Either<TelegramError, ListPage<T>>,
) {
    private val loading = Mutex()
    private val viewers = MutableStateFlow(persistentMapOf<K, Int>())

    fun view(key: K): Flow<PagedList<T>> = channelFlow {
        val isFirstViewer = viewers.updateAndGet { it.putting(key, (it[key] ?: 0) + 1) }[key] == 1
        try {
            if (isFirstViewer) launch { refresh(key) }
            store.state.map { lists(it)[key] ?: PagedList() }.distinctUntilChanged().collect { send(it) }
        } finally {
            val isLastViewer = viewers.updateAndGet { all ->
                val left = (all[key] ?: 1) - 1
                if (left == 0) all.removing(key) else all.putting(key, left)
            }[key] == null
            if (isLastViewer) drop(key)
        }
    }

    suspend fun loadMore(key: K): Either<TelegramError, Boolean> = loading.withLock {
        val list = lists(store.state.value)[key]
        if (list != null && list.isLoaded && !list.canLoadMore) return@withLock false.right()
        val loaded = list?.items.orEmpty()
        page(key, loaded).map { next ->
            store.update { state ->
                put(state, key, (lists(state)[key] ?: PagedList()).withPage(next, loaded.isEmpty(), id))
            }
            next.items.isNotEmpty()
        }
    }

    fun edit(transform: (K, PagedList<T>) -> PagedList<T>) = store.update { state ->
        var all = lists(state)
        for ((key, value) in lists(state)) all = all.putting(key, transform(key, value))
        withLists(state, all)
    }

    suspend fun refresh(predicate: (K) -> Boolean) {
        for (key in lists(store.state.value).keys.filter(predicate)) refresh(key)
    }

    private suspend fun refresh(key: K) = loading.withLock {
        page(key, []).onRight { first ->
            store.update { state ->
                put(state, key, (lists(state)[key] ?: PagedList()).withPage(first, isFirst = true, id))
            }
        }.onLeft { Logger.e { "A list wasn't loaded: $it" } }
    }

    private fun put(
        state: AccountState,
        key: K,
        list: PagedList<T>,
    ): AccountState = withLists(state, lists(state).putting(key, list))

    // Adapted from TelegramCore's contexts, which go with the last screen holding them: a list nobody views is dropped.
    private fun drop(key: K) = store.update { state ->
        if (key in viewers.value) state else withLists(state, lists(state).removing(key))
    }
}
