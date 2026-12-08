package com.xbot.kotogram.core.telegram.paging

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.store.ListSlot

internal class ListPages<T, P>(
    val load: suspend (loaded: ListSlot<T, P>) -> Either<TelegramError, P>,
    val items: (P) -> List<T>,
    val identity: (T) -> Any,
    val totalCount: (P) -> Int?,
    val nextOffset: (P) -> String,
    val isComplete: (page: P, count: Int) -> Boolean,
)
