package com.xbot.kotogram.core.telegram.paging

import arrow.core.getOrElse
import com.jamal_aliev.paginator.core.cache.reactive.InitialSyncPolicy
import com.jamal_aliev.paginator.core.page.PaginatorUiState
import com.jamal_aliev.paginator.cursor.CursorPagingCore
import com.jamal_aliev.paginator.cursor.MutableCursorPaginator
import com.jamal_aliev.paginator.cursor.bookmark.CursorBookmark
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorInsertPosition.Head
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorPaginatorReactiveCache
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Inserted
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Invalidate
import com.jamal_aliev.paginator.cursor.dsl.mutableCursorPaginator
import com.jamal_aliev.paginator.cursor.exception.EndOfCursorFeedException
import com.jamal_aliev.paginator.cursor.extension.any
import com.jamal_aliev.paginator.cursor.extension.flatten
import com.jamal_aliev.paginator.cursor.extension.observe
import com.jamal_aliev.paginator.cursor.extension.uiState
import com.jamal_aliev.paginator.cursor.load.CursorLoadResult
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.TelegramException
import com.xbot.kotogram.core.telegram.store.AccountStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Adapted from TelegramCore's list contexts: TDLib's pages, kept current by the account's actions until it is closed.
@Suppress("TooManyFunctions")
internal class CursorPagedContext<K : Any, T, P, ID : Any>(
    private val store: AccountStore,
    parent: CoroutineScope,
    private val spec: PagedContextSpec<K, T, P, ID>,
) : PagedContext<T, P> {
    private val scope = CoroutineScope(parent.coroutineContext + SupervisorJob(parent.coroutineContext[Job]))

    private val paginator: MutableCursorPaginator<K, T> =
        mutableCursorPaginator(capacity = CursorPagingCore.UNLIMITED_CAPACITY) { load { page(it) } }

    override val firstPage: StateFlow<P?>
        field = MutableStateFlow(null)

    override val totalCount: StateFlow<Int?>
        field = MutableStateFlow(null)

    val hasNext: StateFlow<Boolean>
        field = MutableStateFlow(false)

    val hasPrevious: StateFlow<Boolean>
        field = MutableStateFlow(false)

    private val heads = Channel<CursorReactiveEvent<T, ID>>(Channel.UNLIMITED)

    override val state: StateFlow<PaginatorUiState<T>> =
        paginator.uiState.stateIn(scope, SharingStarted.Eagerly, PaginatorUiState.Idle)

    init {
        paginator.observe(scope, Changes(), initialSync = InitialSyncPolicy.None)
        scope.launch { paginator.restart() }
    }

    override suspend fun loadMore() {
        try {
            paginator.goNextPage()
        } catch (_: EndOfCursorFeedException) {
        }
    }

    suspend fun loadPrevious() {
        try {
            paginator.goPreviousPage()
        } catch (_: EndOfCursorFeedException) {
        }
    }

    override suspend fun refresh() {
        paginator.restart()
    }

    override fun close() {
        scope.cancel()
        paginator.release()
    }

    private suspend fun page(bookmark: CursorBookmark<K>?): CursorLoadResult<K, T> {
        val cursor = bookmark?.self ?: spec.first
        val isFirst = cursor == spec.first
        val isBackward = !isFirst && bookmark?.prev == null && bookmark?.next != null
        val loaded = LoadedItems(if (isFirst) [] else paginator.flatten(), firstPage.value)
        val page = spec.load(cursor, loaded).getOrElse { throw TelegramException(it) }
        if (isFirst) {
            firstPage.value = page
            totalCount.value = spec.totalCount(page)
        }
        // Adapted from TelegramCore's list contexts: an item a later page repeats is kept once.
        val known = loaded.items.mapTo(HashSet(), spec.identity)
        val items = spec.items(page).filter { known.add(spec.identity(it)) }
        val now = LoadedItems(if (isBackward) items + loaded.items else loaded.items + items, firstPage.value)
        val next = if (isBackward) bookmark?.next else spec.next(page, now)
        val previous = if (isFirst || isBackward) spec.previous(page, now) else bookmark?.prev
        if (!isBackward) hasNext.value = next != null
        if (isFirst || isBackward) hasPrevious.value = previous != null
        return CursorLoadResult(items, bookmark = CursorBookmark(previous, cursor, next))
    }

    private suspend fun refreshHead() {
        val page = spec.load(spec.first, LoadedItems([], firstPage.value)).getOrNull() ?: return
        firstPage.value = page
        val fresh = spec.items(page).filterNot { isLoaded(spec.identity(it)) }
        if (fresh.isNotEmpty()) heads.send(
            counted(
                CursorReactiveEvent.Batch(
                    fresh.reversed().map {
                        Inserted(it, Head)
                    },
                ),
            ),
        )
    }

    // Adapted from TelegramCore's contexts, which count what joins and leaves a list past its loaded part.
    private fun counted(event: CursorReactiveEvent<T, ID>): CursorReactiveEvent<T, ID> {
        if (event is CursorReactiveEvent.Batch) {
            event.events.forEach(::counted)
        } else {
            val change = changeOf(event)
            if (change != 0) totalCount.update { count -> count?.let { maxOf(0, it + change) } }
        }
        return event
    }

    private fun changeOf(event: CursorReactiveEvent<T, ID>): Int = when (event) {
        is CursorReactiveEvent.Removed -> -1
        is CursorReactiveEvent.Inserted -> if (isLoaded(spec.identity(event.item))) 0 else 1
        else -> 0
    }

    // Workaround: Paginator 10.4.0 shows no list that a refresh or a removal leaves empty, so the context starts over.
    private fun CursorReactiveEvent<T, ID>.reloads(): Boolean =
        this == Invalidate || (this is CursorReactiveEvent.Batch && events.any { it.reloads() })

    private fun ListChange<T, P, ID>.isEmptiedBy(event: CursorReactiveEvent<T, ID>): Boolean {
        val removed = removalsOf(event) ?: return false
        return items.isNotEmpty() && items.all { spec.identity(it) in removed }
    }

    private fun removalsOf(event: CursorReactiveEvent<T, ID>): Set<ID>? = when (event) {
        is CursorReactiveEvent.Removed -> setOf(event.identity)
        is CursorReactiveEvent.Batch -> event.events.map { removalsOf(it) ?: return null }.flatten().toSet()
        else -> null
    }

    private fun isLoaded(identity: ID): Boolean = paginator.any { spec.identity(it) == identity }

    private inner class Changes : CursorPaginatorReactiveCache<T, ID> {
        override fun identity(item: T): ID = spec.identity(item)

        override fun changes(): Flow<CursorReactiveEvent<T, ID>> = merge(
            store.changes.mapNotNull { change ->
                firstPage.update { page -> page?.let { spec.events.firstPageOf(change.action, it) } }
                val list = ListChange(change, paginator::flatten, spec.identity, firstPage.value)
                if (spec.events.refreshesHead(change.action, list)) scope.launch { refreshHead() }
                val event = spec.events.eventOf(change.action, list)
                if (event != null && (event.reloads() || list.isEmptiedBy(event))) {
                    scope.launch { paginator.restart() }
                    null
                } else {
                    event?.let(::counted)
                }
            },
            heads.receiveAsFlow(),
        )
    }
}
