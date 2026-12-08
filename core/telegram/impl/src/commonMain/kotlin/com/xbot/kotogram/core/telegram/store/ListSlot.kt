package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.LoadedList

internal data class ListSlot<T, P>(
    val list: LoadedList<T> = LoadedList(),
    val firstPage: P? = null,
    val nextOffset: String = "",
    val viewers: Int = 0,
    val generation: Int = 0,
) : StoreState()
