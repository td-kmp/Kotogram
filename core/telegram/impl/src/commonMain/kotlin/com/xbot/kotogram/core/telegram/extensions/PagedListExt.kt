package com.xbot.kotogram.core.telegram.extensions

import com.xbot.kotogram.core.telegram.PagedList
import com.xbot.kotogram.core.telegram.store.ListPage

// Adapted from TelegramCore's PeerInvitationImportersContext: a fresh first page replaces the list, later ones append.
internal fun <T> PagedList<T>.withPage(
    page: ListPage<T>,
    isFirst: Boolean,
    id: (T) -> Any,
): PagedList<T> {
    val kept = if (isFirst) emptyList() else items
    val known = kept.mapTo(HashSet(), id)
    val merged = kept + page.items.filter { id(it) !in known }
    val total = page.totalCount
    return PagedList(
        items = merged,
        totalCount = maxOf(total ?: merged.size, merged.size),
        isLoaded = true,
        canLoadMore = page.items.isNotEmpty() && (total == null || merged.size < total),
    )
}

internal fun <T> PagedList<T>.adding(
    item: T,
    id: (T) -> Any,
): PagedList<T> = if (items.any { id(it) == id(item) }) {
    replacing(item, id)
} else {
    copy(items = listOf(item) + items, totalCount = totalCount + 1)
}

internal fun <T> PagedList<T>.replacing(
    item: T,
    id: (T) -> Any,
): PagedList<T> = copy(items = items.map { if (id(it) == id(item)) item else it })

internal fun <T> PagedList<T>.removing(predicate: (T) -> Boolean): PagedList<T> {
    val kept = items.filterNot(predicate)
    val removed = items.size - kept.size
    return if (removed == 0) this else copy(items = kept, totalCount = maxOf(0, totalCount - removed))
}

internal fun <T> PagedList<T>.leaving(item: T): PagedList<T> =
    copy(items = items - item, totalCount = maxOf(0, totalCount - 1))

internal fun <T> PagedList<T>.cleared(): PagedList<T> = copy(items = [], totalCount = 0, canLoadMore = false)
