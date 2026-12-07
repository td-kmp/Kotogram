package com.xbot.kotogram.core.telegram.payments

import arrow.core.Either
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.StarAmount
import io.xbot.tdlib.api.StarSubscription
import io.xbot.tdlib.api.StarSubscriptions
import io.xbot.tdlib.api.StarTransaction
import io.xbot.tdlib.api.StarTransactions
import io.xbot.tdlib.api.TransactionDirection
import kotlinx.coroutines.flow.Flow

interface StarsRepository {
    fun ownedStarCount(): Flow<StarAmount?>

    fun starTransactionsContext(
        ownerId: MessageSender,
        subscriptionId: String,
        direction: TransactionDirection?,
    ): PagedContext<StarTransaction, StarTransactions>

    fun starSubscriptionsContext(onlyExpiring: Boolean): PagedContext<StarSubscription, StarSubscriptions>

    suspend fun editStarSubscription(
        subscriptionId: String,
        isCanceled: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun reuseStarSubscription(subscriptionId: String): Either<TelegramError, Unit>
}
