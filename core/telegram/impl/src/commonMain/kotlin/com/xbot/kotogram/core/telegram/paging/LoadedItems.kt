package com.xbot.kotogram.core.telegram.paging

internal class LoadedItems<T, P>(
    val items: List<T>,
    val firstPage: P?,
) {
    val count: Int get() = items.size

    val last: T? get() = items.lastOrNull()
}
