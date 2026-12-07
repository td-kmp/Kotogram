package com.xbot.kotogram.core.telegram.paging

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError

internal class PagedContextSpec<K : Any, T, P, ID : Any>(
    val first: K,
    val load: suspend (cursor: K, loaded: LoadedItems<T, P>) -> Either<TelegramError, P>,
    val items: (P) -> List<T>,
    val next: (page: P, loaded: LoadedItems<T, P>) -> K?,
    val previous: (page: P, loaded: LoadedItems<T, P>) -> K?,
    val identity: (T) -> ID,
    val totalCount: (P) -> Int?,
    val events: PagedContextEvents<T, P, ID>,
)
