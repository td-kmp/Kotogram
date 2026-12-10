package com.xbot.kotogram.core.telegram.extensions

import com.xbot.kotogram.core.telegram.LoadedList
import kotlinx.collections.immutable.toPersistentList

internal fun <T> LoadedList<T>.inserting(
    item: T,
    isSame: (T) -> Boolean,
): LoadedList<T> {
    val at = items.indexOfFirst(isSame)
    return when {
        at < 0 -> copy(items = items.toPersistentList().addingAt(0, item), totalCount = totalCount?.plus(1))
        items[at] === item -> this
        else -> copy(items = items.toPersistentList().replacingAt(at, item))
    }
}

internal fun <T> LoadedList<T>.placing(
    item: T,
    isSame: (T) -> Boolean,
    precedes: (T) -> Boolean,
): LoadedList<T> {
    if (items.any(isSame)) return replacing(isSame) { item }
    val at = items.indexOfFirst(precedes).takeIf { it >= 0 } ?: items.size
    return copy(items = items.toPersistentList().addingAt(at, item), totalCount = totalCount?.plus(1))
}

internal fun <T> LoadedList<T>.insertingFirst(
    item: T,
    isSame: (T) -> Boolean,
): LoadedList<T> {
    val rest = items.filterNot(isSame)
    val count = if (rest.size == items.size) totalCount?.plus(1) else totalCount
    return copy(items = rest.toPersistentList().addingAt(0, item), totalCount = count)
}

internal fun <T> LoadedList<T>.replacing(
    isSame: (T) -> Boolean,
    change: (T) -> T,
): LoadedList<T> {
    val at = items.indexOfFirst(isSame)
    if (at < 0) return this
    val changed = change(items[at])
    return if (changed === items[at]) this else copy(items = items.toPersistentList().replacingAt(at, changed))
}

internal fun <T> LoadedList<T>.replacingAll(change: (T) -> T): LoadedList<T> {
    val changed = items.map(change)
    return if (changed.indices.all { changed[it] === items[it] }) this else copy(items = changed.toPersistentList())
}

internal fun <T> LoadedList<T>.removing(isGone: (T) -> Boolean): LoadedList<T> {
    val at = items.indexOfFirst(isGone)
    return when {
        at >= 0 -> copy(items = items.toPersistentList().removingAt(at), totalCount = totalCount?.minus(1))
        isComplete || totalCount == null -> this
        else -> copy(totalCount = null)
    }
}

internal fun <T> LoadedList<T>.removingMember(isGone: (T) -> Boolean): LoadedList<T> =
    if (items.any(isGone)) removing(isGone) else counting(-1)

internal fun <T> LoadedList<T>.removingLoaded(isGone: (T) -> Boolean): LoadedList<T> {
    val kept = items.filterNot(isGone)
    val removed = items.size - kept.size
    return if (removed == 0) this else copy(items = kept.toPersistentList(), totalCount = totalCount?.minus(removed))
}

internal fun <T, ID> LoadedList<T>.removingAll(
    ids: Collection<ID>,
    identity: (T) -> ID,
): LoadedList<T> {
    val kept = items.filterNot { identity(it) in ids }
    val removed = items.size - kept.size
    val count = if (removed == ids.size || isComplete) totalCount?.minus(removed) else null
    return if (removed == 0 && count == totalCount) this else copy(items = kept.toPersistentList(), totalCount = count)
}

internal fun <T> LoadedList<T>.counting(change: Int): LoadedList<T> {
    val count = totalCount ?: return this
    return if (change == 0) this else copy(totalCount = (count + change).coerceAtLeast(0))
}
