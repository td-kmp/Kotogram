package com.xbot.kotogram.core.telegram.payments

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.GiftResalePrice
import io.xbot.tdlib.api.MessageSender

interface StarGiftOfferRepository {
    suspend fun sendGiftPurchaseOffer(
        ownerId: MessageSender,
        giftName: String,
        price: GiftResalePrice,
        duration: Int,
        paidMessageStarCount: Long,
    ): Either<TelegramError, Unit>

    suspend fun processGiftPurchaseOffer(
        messageId: Long,
        accept: Boolean,
    ): Either<TelegramError, Unit>
}
