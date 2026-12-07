package com.xbot.kotogram.core.telegram.store

import arrow.core.Either
import arrow.core.right
import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.PagedList
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.withPage
import kotlinx.collections.immutable.PersistentMap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Adapted from TelegramCore's PeerInvitationImportersContext: an unopened list reloads its first page, then loads more.
internal class PagedListLoader<K : Any, T : Any>(
    store: AccountStore,
    lists: (AccountState) -> PersistentMap<K, PagedList<T>>,
    withLists: (AccountState, PersistentMap<K, PagedList<T>>) -> AccountState,
    private val id: (T) -> Any,
    private val page: suspend (key: K, loaded: List<T>) -> Either<TelegramError, ListPage<T>>,
) {
    private val entries = ViewedEntries(store, lists, withLists)

    fun view(key: K): Flow<PagedList<T>> = entries
        .view(key) { isFirstViewer -> if (isFirstViewer || entries[key]?.isLoaded != true) loadFirstPage(key) }
        .map { it ?: PagedList() }

    suspend fun loadMore(key: K): Either<TelegramError, Boolean> = entries.loading(key) {
        val list = entries[key]
        if (list != null && list.isLoaded && !list.canLoadMore) return@loading false.right()
        val loaded = list?.items.orEmpty()
        page(key, loaded).map { next ->
            entries.put(key) { (it ?: PagedList()).withPage(next, loaded.isEmpty(), id) }
            next.items.isNotEmpty()
        }
    }

    fun edit(transform: (K, PagedList<T>) -> PagedList<T>) = entries.edit(transform)

    suspend fun refresh(predicate: (K) -> Boolean) {
        for (key in entries.keys.filter(predicate)) entries.loading(key) { loadFirstPage(key) }
    }

    private suspend fun loadFirstPage(key: K) {
        page(key, [])
            .onRight { first -> entries.put(key) { (it ?: PagedList()).withPage(first, isFirst = true, id) } }
            .onLeft { Logger.e { "A list wasn't loaded: $it" } }
    }
}
