package com.xbot.kotogram.core.telegram.payments

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.GiftAuctionAcquiredGifts
import io.xbot.tdlib.api.GiftAuctionState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface StarGiftAuctionRepository {
    val activeGiftAuctions: StateFlow<List<GiftAuctionState>>

    fun giftAuctionState(auctionId: String): Flow<GiftAuctionState?>

    suspend fun getGiftAuctionAcquiredGifts(giftId: Long): Either<TelegramError, GiftAuctionAcquiredGifts>

    suspend fun placeGiftAuctionBid(
        giftId: Long,
        starCount: Long,
        userId: Long,
        text: FormattedText,
        isPrivate: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun increaseGiftAuctionBid(
        giftId: Long,
        starCount: Long,
    ): Either<TelegramError, Unit>
}
