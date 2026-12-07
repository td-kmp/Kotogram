package com.xbot.kotogram.core.telegram

import com.jamal_aliev.paginator.core.page.PaginatorUiState
import kotlinx.coroutines.flow.StateFlow

// Adapted from TelegramCore's list contexts, as ProfileGiftsContext: a list a screen holds while it shows, then closes.
interface PagedContext<T, P> : AutoCloseable {
    val state: StateFlow<PaginatorUiState<T>>

    val firstPage: StateFlow<P?>

    val totalCount: StateFlow<Int?>

    suspend fun loadMore()

    suspend fun refresh()
}
