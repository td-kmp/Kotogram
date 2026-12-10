package com.xbot.kotogram.core.telegram

import arrow.core.Either
import kotlinx.coroutines.flow.Flow

// Adapted from TelegramCore's list contexts, as ProfileGiftsContext: TDLib's pages, kept current while viewed.
interface PagedContext<T, P> {
    val list: Flow<LoadedList<T>>
    val firstPage: Flow<P?>

    suspend fun loadMore(): Either<TelegramError, Unit>

    suspend fun refresh(): Either<TelegramError, Unit>
}
