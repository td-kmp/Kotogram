package com.xbot.kotogram.core.telegram.payments

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.AcceptGiftOnChainPurchaseOffer
import io.xbot.tdlib.api.CancelGiftOnChainPurchaseOffer
import io.xbot.tdlib.api.DeclineGiftOnChainPurchaseOffer
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.GetGiftOnChainDelistingTransaction
import io.xbot.tdlib.api.GetGiftOnChainListingTransaction
import io.xbot.tdlib.api.GetGiftOnChainPurchaseTransaction
import io.xbot.tdlib.api.GiftOnChainPurchaseOfferTransaction
import io.xbot.tdlib.api.GiftOnChainSaleTransaction
import io.xbot.tdlib.api.GiftResalePrice
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.ProcessGiftPurchaseOffer
import io.xbot.tdlib.api.SendGiftOnChainPurchaseOffer
import io.xbot.tdlib.api.SendGiftPurchaseOffer

// Adapted from TelegramCore's StarGiftsOffers, over TDLib's purchase offers.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultStarGiftOfferRepository(
    private val client: AccountClient,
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

    override suspend fun sendGiftOnChainPurchaseOffer(
        giftName: String,
        gramAmount: Long,
        duration: Int,
    ): Either<TelegramError, GiftOnChainPurchaseOfferTransaction> = client.request(
        SendGiftOnChainPurchaseOffer(giftName = giftName, gramAmount = gramAmount, duration = duration),
    )

    override suspend fun cancelGiftOnChainPurchaseOffer(
        messageId: Long,
    ): Either<TelegramError, GiftOnChainPurchaseOfferTransaction> =
        client.request(CancelGiftOnChainPurchaseOffer(messageId = messageId))

    override suspend fun acceptGiftOnChainPurchaseOffer(
        messageId: Long,
    ): Either<TelegramError, GiftOnChainPurchaseOfferTransaction> =
        client.request(AcceptGiftOnChainPurchaseOffer(messageId = messageId))

    override suspend fun declineGiftOnChainPurchaseOffer(messageId: Long): Either<TelegramError, Unit> =
        client.request(DeclineGiftOnChainPurchaseOffer(messageId = messageId)).map { }

    override suspend fun getGiftOnChainPurchaseTransaction(
        giftName: String,
        ownerId: MessageSender,
        gramAmount: Long,
        text: FormattedText,
        isPrivate: Boolean,
    ): Either<TelegramError, GiftOnChainSaleTransaction> = client.request(
        GetGiftOnChainPurchaseTransaction(
            giftName = giftName,
            ownerId = ownerId,
            gramAmount = gramAmount,
            text = text,
            isPrivate = isPrivate,
        ),
    )

    override suspend fun getGiftOnChainListingTransaction(
        giftName: String,
        gramAmount: Long,
    ): Either<TelegramError, GiftOnChainSaleTransaction> = client.request(
        GetGiftOnChainListingTransaction(giftName = giftName, gramAmount = gramAmount),
    )

    override suspend fun getGiftOnChainDelistingTransaction(
        giftName: String,
    ): Either<TelegramError, GiftOnChainSaleTransaction> =
        client.request(GetGiftOnChainDelistingTransaction(giftName = giftName))
}
