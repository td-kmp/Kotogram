package com.xbot.kotogram.core.telegram.payments

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.stateView
import com.xbot.kotogram.core.telegram.extensions.view
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.fillingGiftAuction
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.CloseGiftAuction
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.GetGiftAuctionAcquiredGifts
import io.xbot.tdlib.api.GetGiftAuctionState
import io.xbot.tdlib.api.GiftAuctionAcquiredGifts
import io.xbot.tdlib.api.GiftAuctionState
import io.xbot.tdlib.api.IncreaseGiftAuctionBid
import io.xbot.tdlib.api.OpenGiftAuction
import io.xbot.tdlib.api.PlaceGiftAuctionBid
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext

// Adapted from TelegramCore's GiftAuctionContext: the auction is open in TDLib while it is viewed.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultStarGiftAuctionRepository(
    private val store: AccountStore,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val client: TdClient,
) : StarGiftAuctionRepository {
    override val activeGiftAuctions: StateFlow<List<GiftAuctionState>> =
        store.stateView(scope) { it.payments.activeGiftAuctions }

    override fun giftAuctionState(auctionId: String): Flow<GiftAuctionState?> = channelFlow {
        val loaded = client.request(GetGiftAuctionState(auctionId = auctionId)).getOrNull()
        if (loaded == null) {
            send(null)
            return@channelFlow
        }
        val giftId = loaded.gift.id
        store.update { state -> state.copy(payments = state.payments.fillingGiftAuction(loaded)) }
        try {
            client.request(OpenGiftAuction(giftId = giftId))
            store.view { it.payments.giftAuctionStates[giftId] }.collect { send(it) }
        } finally {
            withContext(NonCancellable) { client.request(CloseGiftAuction(giftId = giftId)) }
        }
    }

    override suspend fun getGiftAuctionAcquiredGifts(giftId: Long): Either<TelegramError, GiftAuctionAcquiredGifts> =
        client.request(GetGiftAuctionAcquiredGifts(giftId = giftId))

    override suspend fun placeGiftAuctionBid(
        giftId: Long,
        starCount: Long,
        userId: Long,
        text: FormattedText,
        isPrivate: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        PlaceGiftAuctionBid(
            giftId = giftId,
            starCount = starCount,
            userId = userId,
            text = text,
            isPrivate = isPrivate,
        ),
    ).map { }

    override suspend fun increaseGiftAuctionBid(
        giftId: Long,
        starCount: Long,
    ): Either<TelegramError, Unit> =
        client.request(IncreaseGiftAuctionBid(giftId = giftId, starCount = starCount)).map { }
}
