package com.xbot.kotogram.core.telegram.payments

import arrow.core.Either
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.cancelingStarSubscription
import com.xbot.kotogram.core.telegram.extensions.me
import com.xbot.kotogram.core.telegram.extensions.offsetContext
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.StarTransactionsKey
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.EditStarSubscription
import io.xbot.tdlib.api.GetStarSubscriptions
import io.xbot.tdlib.api.GetStarTransactions
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.MessageSenderUser
import io.xbot.tdlib.api.ReuseStarSubscription
import io.xbot.tdlib.api.StarAmount
import io.xbot.tdlib.api.StarSubscription
import io.xbot.tdlib.api.StarSubscriptions
import io.xbot.tdlib.api.StarTransaction
import io.xbot.tdlib.api.StarTransactions
import io.xbot.tdlib.api.TransactionDirection
import io.xbot.tdlib.api.UpdateOwnedStarCount
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

// Adapted from TelegramCore's StarsContext, StarsTransactionsContext and StarsSubscriptionsContext.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultStarsRepository(
    private val store: AccountStore,
    private val client: TdClient,
) : StarsRepository {
    override fun ownedStarCount(): Flow<StarAmount?> = flow {
        // Adapted from TDLib's StarManager.reload_owned_star_count: one transaction asked, the balance comes as an update.
        val me = store.me
        if (store.state.value.payments.ownedStarCount == null && me != null) {
            client.request(GetStarTransactions(ownerId = me, limit = 1))
        }
        emitAll(store.state.map { it.payments.ownedStarCount }.distinctUntilChanged())
    }

    override fun starTransactionsContext(
        ownerId: MessageSender,
        subscriptionId: String,
        direction: TransactionDirection?,
    ): PagedContext<StarTransaction, StarTransactions> = store.offsetContext(
        key = StarTransactionsKey(ownerId, subscriptionId, direction),
        slots = { it.payments.starTransactions },
        setSlots = { copy(payments = payments.copy(starTransactions = it)) },
        load = { client.request(GetStarTransactions(ownerId, subscriptionId, direction, offset = it, limit = PAGE)) },
        items = StarTransactions::transactions,
        nextOffset = StarTransactions::nextOffset,
        identity = StarTransaction::id,
        follow = { if (ownerId == store.me) client.updatesOf<UpdateOwnedStarCount>().collect { refreshHead() } },
    )

    override fun starSubscriptionsContext(onlyExpiring: Boolean): PagedContext<StarSubscription, StarSubscriptions> =
        store.offsetContext(
            key = onlyExpiring,
            slots = { it.payments.starSubscriptions },
            setSlots = { copy(payments = payments.copy(starSubscriptions = it)) },
            load = { client.request(GetStarSubscriptions(onlyExpiring = onlyExpiring, offset = it)) },
            items = StarSubscriptions::subscriptions,
            nextOffset = StarSubscriptions::nextOffset,
            identity = StarSubscription::id,
        )

    override suspend fun editStarSubscription(
        subscriptionId: String,
        isCanceled: Boolean,
    ): Either<TelegramError, Unit> =
        client.request(EditStarSubscription(subscriptionId = subscriptionId, isCanceled = isCanceled)).map {
            store.update { it.copy(payments = it.payments.cancelingStarSubscription(subscriptionId, isCanceled)) }
        }

    override suspend fun reuseStarSubscription(subscriptionId: String): Either<TelegramError, Unit> =
        client.request(ReuseStarSubscription(subscriptionId = subscriptionId)).map { }

    private companion object {
        const val PAGE = 50
    }
}
