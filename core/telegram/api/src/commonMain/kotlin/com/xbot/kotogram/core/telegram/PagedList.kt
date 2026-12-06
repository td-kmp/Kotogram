package com.xbot.kotogram.core.telegram

data class PagedList<T>(
    val items: List<T> = [],
    val totalCount: Int = 0,
    val isLoaded: Boolean = false,
    val canLoadMore: Boolean = false,
)
