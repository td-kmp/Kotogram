package com.xbot.kotogram.core.telegram.extensions

import com.xbot.kotogram.core.telegram.LoadedList
import com.xbot.kotogram.core.telegram.store.ListSlot

internal inline fun <T, P> ListSlot<T, P>.editingList(change: LoadedList<T>.() -> LoadedList<T>): ListSlot<T, P> {
    val changed = list.change()
    return if (changed === list) this else copy(list = changed)
}

internal inline fun <T, P> ListSlot<T, P>.editingFirstPage(change: P.() -> P): ListSlot<T, P> {
    val page = firstPage ?: return this
    val changed = page.change()
    return if (changed === page) this else copy(firstPage = changed)
}

internal fun <T, P> ListSlot<T, P>.reloading(): ListSlot<T, P> =
    ListSlot(list = LoadedList(isLoading = list.isLoading), viewers = viewers, generation = generation + 1)
