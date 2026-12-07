package com.xbot.kotogram.core.telegram.paging

import com.jamal_aliev.paginator.cursor.cache.reactive.CursorInsertPosition.AfterIdentity
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorInsertPosition.Head
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Batch
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Inserted
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Moved
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Removed
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Updated
import com.xbot.kotogram.core.telegram.store.AccountState
import com.xbot.kotogram.core.telegram.store.StoreChange

internal class ListChange<T, P, ID : Any>(
    private val change: StoreChange,
    loaded: () -> List<T>,
    private val identity: (T) -> ID,
    val firstPage: P?,
) {
    val before: AccountState get() = change.before

    val after: AccountState get() = change.after

    val items: List<T> by lazy(loaded)

    operator fun get(id: ID): T? = items.firstOrNull { identity(it) == id }

    operator fun contains(id: ID): Boolean = get(id) != null

    // Adapted from TelegramCore's contexts, which set their items anew: what isn't after its neighbour is moved there.
    fun arranging(arranged: List<T>): CursorReactiveEvent<T, ID>? {
        val kept = arranged.mapTo(HashSet(), identity)
        val gone = items.filter { identity(it) !in kept }
        val current = items.filter { identity(it) in kept }.toMutableList()
        val placed = arranged.mapIndexedNotNull { index, item ->
            val id = identity(item)
            val after = arranged.getOrNull(index - 1)?.let(identity)
            val at = current.indexOfFirst { identity(it) == id }
            val isPlaced = at >= 0 && if (after == null) at == 0 else at > 0 && identity(current[at - 1]) == after
            when {
                isPlaced && current[at] == item -> null

                isPlaced -> Updated(item).also { current[at] = item }

                else -> {
                    if (at >= 0) current.removeAt(at)
                    current.add(if (after == null) 0 else current.indexOfFirst { identity(it) == after } + 1, item)
                    val position = after?.let(::AfterIdentity) ?: Head
                    if (at >= 0) Moved(item, position) else Inserted(item, position)
                }
            }
        }
        val events: List<CursorReactiveEvent<T, ID>> = gone.map { Removed(identity(it)) } + placed
        return if (events.isEmpty()) null else Batch(events)
    }
}
