package com.xbot.kotogram.core.telegram.payments

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.request
import io.xbot.tdlib.api.GiftResalePrice
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.ProcessGiftPurchaseOffer
import io.xbot.tdlib.api.SendGiftPurchaseOffer
import io.xbot.tdlib.client.TdClient

// Adapted from TelegramCore's StarGiftsOffers, over TDLib's purchase offers.
internal class DefaultStarGiftOfferRepository(
    private val client: TdClient,
) : StarGiftOfferRepository {
    override suspend fun sendGiftPurchaseOffer(
        ownerId: MessageSender,
        giftName: String,
        price: GiftResalePrice,
        duration: Int,
        paidMessageStarCount: Long,
    ): Either<TelegramError, Unit> = client.request(
        SendGiftPurchaseOffer(
            ownerId = ownerId,
            giftName = giftName,
            price = price,
            duration = duration,
            paidMessageStarCount = paidMessageStarCount,
        ),
    ).map { }

    override suspend fun processGiftPurchaseOffer(
        messageId: Long,
        accept: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ProcessGiftPurchaseOffer(messageId = messageId, accept = accept),
    ).map { }
}
