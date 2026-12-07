package com.xbot.kotogram.core.telegram.account

import com.jamal_aliev.paginator.core.page.PaginatorUiState

internal val <T> PaginatorUiState<T>.items: List<T>
    get() = (this as? PaginatorUiState.Content)?.items.orEmpty()

internal val PaginatorUiState<*>.isLoaded: Boolean
    get() = this is PaginatorUiState.Content || this is PaginatorUiState.Empty
