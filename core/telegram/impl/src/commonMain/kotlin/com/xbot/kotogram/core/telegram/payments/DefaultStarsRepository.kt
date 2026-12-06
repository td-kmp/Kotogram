package com.xbot.kotogram.core.telegram.payments

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.appending
import com.xbot.kotogram.core.telegram.extensions.prepending
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.PageLoader
import com.xbot.kotogram.core.telegram.store.StarTransactionsKey
import io.xbot.tdlib.api.EditStarSubscription
import io.xbot.tdlib.api.GetStarSubscriptions
import io.xbot.tdlib.api.GetStarTransactions
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.MessageSenderUser
import io.xbot.tdlib.api.ReuseStarSubscription
import io.xbot.tdlib.api.StarAmount
import io.xbot.tdlib.api.StarSubscriptions
import io.xbot.tdlib.api.StarTransactions
import io.xbot.tdlib.api.TransactionDirection
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Adapted from TelegramCore's StarsContext, StarsTransactionsContext and StarsSubscriptionsContext.
internal class DefaultStarsRepository(
    private val store: AccountStore,
    private val client: TdClient,
) : StarsRepository {
    private val transactions = PageLoader(
        store = store,
        pages = { it.payments.starTransactions },
        withPages = { state, pages -> state.copy(payments = state.payments.copy(starTransactions = pages)) },
        nextOffset = StarTransactions::nextOffset,
        appending = StarTransactions::appending,
    ) { key, offset ->
        val request = GetStarTransactions(
            ownerId = key.ownerId,
            subscriptionId = key.subscriptionId,
            direction = key.direction,
            offset = offset,
            limit = PAGE,
        )
        client.request(request)
    }

    private val subscriptions = PageLoader(
        store = store,
        pages = { it.payments.starSubscriptions },
        withPages = { state, pages -> state.copy(payments = state.payments.copy(starSubscriptions = pages)) },
        nextOffset = StarSubscriptions::nextOffset,
        appending = StarSubscriptions::appending,
    ) { onlyExpiring, offset -> client.request(GetStarSubscriptions(onlyExpiring = onlyExpiring, offset = offset)) }

    override fun ownedStarCount(): Flow<StarAmount?> = flow {
        // Adapted from TDLib's StarManager.reload_owned_star_count: one transaction asked, the balance comes as an update.
        val me = me()
        if (store.state.value.payments.ownedStarCount == null && me != null) {
            client.request(GetStarTransactions(ownerId = me, limit = 1))
        }
        emitAll(store.state.map { it.payments.ownedStarCount }.distinctUntilChanged())
    }

    override fun starTransactions(
        ownerId: MessageSender,
        subscriptionId: String,
        direction: TransactionDirection?,
    ): Flow<StarTransactions?> = channelFlow {
        val key = StarTransactionsKey(ownerId, subscriptionId, direction)
        if (ownerId == me()) {
            launch {
                store.state.map { it.payments.ownedStarCount }.distinctUntilChanged().drop(1).collect {
                    transactions.refreshFirstPage(key, StarTransactions::prepending)
                }
            }
        }
        transactions.view(key).collect { send(it) }
    }

    override suspend fun loadMoreStarTransactions(
        ownerId: MessageSender,
        subscriptionId: String,
        direction: TransactionDirection?,
    ): Either<TelegramError, Boolean> = transactions.loadMore(StarTransactionsKey(ownerId, subscriptionId, direction))

    override fun starSubscriptions(onlyExpiring: Boolean): Flow<StarSubscriptions?> = subscriptions.view(onlyExpiring)

    override suspend fun loadMoreStarSubscriptions(onlyExpiring: Boolean): Either<TelegramError, Boolean> =
        subscriptions.loadMore(onlyExpiring)

    override suspend fun editStarSubscription(
        subscriptionId: String,
        isCanceled: Boolean,
    ): Either<TelegramError, Unit> =
        client.request(EditStarSubscription(subscriptionId = subscriptionId, isCanceled = isCanceled)).map {
            subscriptions.edit { _, page ->
                page.copy(
                    subscriptions = page.subscriptions.map {
                        if (it.id == subscriptionId) it.copy(isCanceled = isCanceled) else it
                    },
                )
            }
        }

    override suspend fun reuseStarSubscription(subscriptionId: String): Either<TelegramError, Unit> =
        client.request(ReuseStarSubscription(subscriptionId = subscriptionId)).map { }

    private fun me(): MessageSender? =
        store.state.value.options.myUserId.takeIf { it != 0L }?.let { MessageSenderUser(userId = it) }

    private companion object {
        const val PAGE = 50
    }
}
