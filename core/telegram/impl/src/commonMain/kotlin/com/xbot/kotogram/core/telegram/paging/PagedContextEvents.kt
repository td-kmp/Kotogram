package com.xbot.kotogram.core.telegram.paging

import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent
import kotlin.reflect.KClass

// Adapted from Paginator's PaginatorReactiveCache: Removed and Inserted are what leaves and joins the whole list.
internal class PagedContextEvents<T, P, ID : Any> {
    @PublishedApi
    internal val cases: MutableList<Pair<KClass<*>, ListChange<T, P, ID>.(Any) -> CursorReactiveEvent<T, ID>?>> =
        mutableListOf()

    @PublishedApi
    internal val firstPageCases: MutableList<Pair<KClass<*>, P.(Any) -> P>> = mutableListOf()

    @PublishedApi
    internal val headCases: MutableList<Pair<KClass<*>, ListChange<T, P, ID>.(Any) -> Boolean>> = mutableListOf()

    inline fun <reified A : Any> on(noinline event: ListChange<T, P, ID>.(A) -> CursorReactiveEvent<T, ID>?) =
        on(A::class) { action -> event(action as A) }

    fun on(
        type: KClass<*>,
        event: ListChange<T, P, ID>.(Any) -> CursorReactiveEvent<T, ID>?,
    ) {
        cases += type to event
    }

    // Adapted from TelegramCore's ProfileGiftsContext.toggleStarGiftsNotifications: the context's own state changes too.
    inline fun <reified A : Any> onFirstPage(noinline change: P.(A) -> P) {
        firstPageCases += A::class to { action -> change(action as A) }
    }

    // Adapted from TelegramCore's StarsTransactionsContextImpl: the first page asked again, and what's new goes on top.
    inline fun <reified A : Any> onRefreshHead(noinline refreshes: ListChange<T, P, ID>.(A) -> Boolean = { true }) {
        headCases += A::class to { action -> refreshes(action as A) }
    }

    fun eventOf(
        action: Any,
        change: ListChange<T, P, ID>,
    ): CursorReactiveEvent<T, ID>? {
        val events = cases.filter { it.first.isInstance(action) }.mapNotNull { it.second(change, action) }
        return when (events.size) {
            0 -> null
            1 -> events.single()
            else -> CursorReactiveEvent.Batch(events)
        }
    }

    fun refreshesHead(
        action: Any,
        change: ListChange<T, P, ID>,
    ): Boolean = headCases.any { it.first.isInstance(action) && it.second(change, action) }

    fun firstPageOf(
        action: Any,
        page: P,
    ): P = firstPageCases.filter {
        it.first.isInstance(action)
    }.fold(page) { changed, case -> case.second(changed, action) }
}
