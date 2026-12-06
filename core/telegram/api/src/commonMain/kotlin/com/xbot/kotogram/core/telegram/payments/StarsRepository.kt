package com.xbot.kotogram.core.telegram.payments

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.StarAmount
import io.xbot.tdlib.api.StarSubscriptions
import io.xbot.tdlib.api.StarTransactions
import io.xbot.tdlib.api.TransactionDirection
import kotlinx.coroutines.flow.Flow

interface StarsRepository {
    fun ownedStarCount(): Flow<StarAmount?>

    fun starTransactions(
        ownerId: MessageSender,
        subscriptionId: String,
        direction: TransactionDirection?,
    ): Flow<StarTransactions?>

    suspend fun loadMoreStarTransactions(
        ownerId: MessageSender,
        subscriptionId: String,
        direction: TransactionDirection?,
    ): Either<TelegramError, Boolean>

    fun starSubscriptions(onlyExpiring: Boolean): Flow<StarSubscriptions?>

    suspend fun loadMoreStarSubscriptions(onlyExpiring: Boolean): Either<TelegramError, Boolean>

    suspend fun editStarSubscription(
        subscriptionId: String,
        isCanceled: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun reuseStarSubscription(subscriptionId: String): Either<TelegramError, Unit>
}
