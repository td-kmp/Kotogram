package com.xbot.kotogram.core.telegram.payments

import arrow.core.Either
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Patched
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.me
import com.xbot.kotogram.core.telegram.extensions.offsetContext
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.StarSubscriptionEdited
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ForScope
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
import kotlinx.coroutines.CoroutineScope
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
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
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
        scope = scope,
        load = { client.request(GetStarTransactions(ownerId, subscriptionId, direction, offset = it, limit = PAGE)) },
        items = StarTransactions::transactions,
        nextOffset = StarTransactions::nextOffset,
        identity = StarTransaction::id,
    ) {
        if (ownerId == store.me) onRefreshHead<UpdateOwnedStarCount>()
    }

    override fun starSubscriptionsContext(onlyExpiring: Boolean): PagedContext<StarSubscription, StarSubscriptions> =
        store.offsetContext(
            scope = scope,
            load = { client.request(GetStarSubscriptions(onlyExpiring = onlyExpiring, offset = it)) },
            items = StarSubscriptions::subscriptions,
            nextOffset = StarSubscriptions::nextOffset,
            identity = StarSubscription::id,
        ) {
            on<StarSubscriptionEdited> { edited ->
                Patched(edited.subscriptionId) { it.copy(isCanceled = edited.isCanceled) }
            }
        }

    override suspend fun editStarSubscription(
        subscriptionId: String,
        isCanceled: Boolean,
    ): Either<TelegramError, Unit> =
        client.request(EditStarSubscription(subscriptionId = subscriptionId, isCanceled = isCanceled)).map {
            store.dispatch(StarSubscriptionEdited(subscriptionId, isCanceled))
        }

    override suspend fun reuseStarSubscription(subscriptionId: String): Either<TelegramError, Unit> =
        client.request(ReuseStarSubscription(subscriptionId = subscriptionId)).map { }

    private companion object {
        const val PAGE = 50
    }
}
