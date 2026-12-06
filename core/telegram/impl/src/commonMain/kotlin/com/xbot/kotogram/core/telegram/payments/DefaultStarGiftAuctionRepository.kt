package com.xbot.kotogram.core.telegram.payments

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.account.TdlibInstance
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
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
internal class DefaultStarGiftAuctionRepository(
    private val store: AccountStore,
    instance: TdlibInstance,
    private val client: TdClient,
) : StarGiftAuctionRepository {
    override val activeGiftAuctions: StateFlow<List<GiftAuctionState>> = store.state
        .map { it.payments.activeGiftAuctions }
        .distinctUntilChanged { old, new -> old === new }
        .stateIn(instance.scope, SharingStarted.Eagerly, store.state.value.payments.activeGiftAuctions)

    override fun giftAuctionState(auctionId: String): Flow<GiftAuctionState?> = channelFlow {
        val loaded = client.request(GetGiftAuctionState(auctionId = auctionId)).getOrNull()
        if (loaded == null) {
            send(null)
            return@channelFlow
        }
        val giftId = loaded.gift.id
        store.update { state ->
            val states = state.payments.giftAuctionStates.putting(giftId, loaded)
            state.copy(payments = state.payments.copy(giftAuctionStates = states))
        }
        client.request(OpenGiftAuction(giftId = giftId))
        try {
            store.state
                .map { it.payments.giftAuctionStates[giftId] }
                .distinctUntilChanged { old, new -> old === new }
                .collect { send(it) }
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
