package com.xbot.kotogram.core.telegram.store

import arrow.core.Either
import arrow.core.right
import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.TelegramError
import kotlinx.collections.immutable.PersistentMap
import kotlinx.coroutines.flow.Flow

// Adapted from TelegramCore's ProfileGiftsContext: TDLib's pages with a next offset, kept whole as TDLib gives them.
internal class PageLoader<K : Any, P : Any>(
    store: AccountStore,
    pages: (AccountState) -> PersistentMap<K, P>,
    withPages: (AccountState, PersistentMap<K, P>) -> AccountState,
    private val nextOffset: (P) -> String,
    private val appending: (P, P) -> P,
    private val page: suspend (key: K, offset: String) -> Either<TelegramError, P>,
) {
    private val entries = ViewedEntries(store, pages, withPages)

    fun view(key: K): Flow<P?> =
        entries.view(key) { isFirstViewer -> if (isFirstViewer || entries[key] == null) loadFirstPage(key) }

    suspend fun loadMore(key: K): Either<TelegramError, Boolean> = entries.loading(key) {
        val loaded = entries[key]
        val offset = loaded?.let(nextOffset).orEmpty()
        if (loaded != null && offset.isEmpty()) return@loading false.right()
        page(key, offset).map { next ->
            entries.put(key) { current -> current?.let { appending(it, next) } ?: next }
            nextOffset(next).isNotEmpty()
        }
    }

    fun edit(transform: (K, P) -> P) = entries.edit(transform)

    suspend fun refreshFirstPage(
        key: K,
        merging: (P, P) -> P,
    ) = entries.loading(key) { loadFirstPage(key, merging) }

    suspend fun refresh(predicate: (K) -> Boolean) {
        for (key in entries.keys.filter(predicate)) entries.loading(key) { loadFirstPage(key) }
    }

    private suspend fun loadFirstPage(
        key: K,
        merging: (P, P) -> P = { _, first -> first },
    ) {
        page(key, "")
            .onRight { first -> entries.put(key) { current -> current?.let { merging(it, first) } ?: first } }
            .onLeft { Logger.e { "A list wasn't loaded: $it" } }
    }
}
