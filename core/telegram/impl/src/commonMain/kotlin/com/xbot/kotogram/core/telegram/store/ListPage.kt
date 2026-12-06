package com.xbot.kotogram.core.telegram.store

internal class ListPage<T>(
    val items: List<T>,
    val totalCount: Int?,
)
