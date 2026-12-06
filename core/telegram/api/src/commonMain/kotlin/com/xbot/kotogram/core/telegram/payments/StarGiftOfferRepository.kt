package com.xbot.kotogram.core.telegram.payments

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.GiftOnChainPurchaseOfferTransaction
import io.xbot.tdlib.api.GiftOnChainSaleTransaction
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

    suspend fun sendGiftOnChainPurchaseOffer(
        giftName: String,
        gramAmount: Long,
        duration: Int,
    ): Either<TelegramError, GiftOnChainPurchaseOfferTransaction>

    suspend fun cancelGiftOnChainPurchaseOffer(
        messageId: Long,
    ): Either<TelegramError, GiftOnChainPurchaseOfferTransaction>

    suspend fun acceptGiftOnChainPurchaseOffer(
        messageId: Long,
    ): Either<TelegramError, GiftOnChainPurchaseOfferTransaction>

    suspend fun declineGiftOnChainPurchaseOffer(messageId: Long): Either<TelegramError, Unit>

    suspend fun getGiftOnChainPurchaseTransaction(
        giftName: String,
        ownerId: MessageSender,
        gramAmount: Long,
        text: FormattedText,
        isPrivate: Boolean,
    ): Either<TelegramError, GiftOnChainSaleTransaction>

    suspend fun getGiftOnChainListingTransaction(
        giftName: String,
        gramAmount: Long,
    ): Either<TelegramError, GiftOnChainSaleTransaction>

    suspend fun getGiftOnChainDelistingTransaction(giftName: String): Either<TelegramError, GiftOnChainSaleTransaction>
}
