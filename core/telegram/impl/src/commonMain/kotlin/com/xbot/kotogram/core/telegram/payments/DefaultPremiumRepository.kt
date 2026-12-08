package com.xbot.kotogram.core.telegram.payments

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.refreshedView
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.NoticesAction
import com.xbot.kotogram.core.telegram.store.bufferedEvents
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.xbot.tdlib.api.ApplyPremiumGiftCode
import io.xbot.tdlib.api.AssignStoreTransaction
import io.xbot.tdlib.api.CanPurchaseFromStore
import io.xbot.tdlib.api.CheckPremiumGiftCode
import io.xbot.tdlib.api.ClickPremiumSubscriptionButton
import io.xbot.tdlib.api.GetGiveawayInfo
import io.xbot.tdlib.api.GetPremiumFeatures
import io.xbot.tdlib.api.GetPremiumGiveawayPaymentOptions
import io.xbot.tdlib.api.GetPremiumInfoSticker
import io.xbot.tdlib.api.GetPremiumLimit
import io.xbot.tdlib.api.GetPremiumState
import io.xbot.tdlib.api.GetPremiumStickerExamples
import io.xbot.tdlib.api.GetStarGiveawayPaymentOptions
import io.xbot.tdlib.api.GiveawayInfo
import io.xbot.tdlib.api.GiveawayParameters
import io.xbot.tdlib.api.LaunchPrepaidGiveaway
import io.xbot.tdlib.api.PremiumFeature
import io.xbot.tdlib.api.PremiumFeatures
import io.xbot.tdlib.api.PremiumGiftCodeInfo
import io.xbot.tdlib.api.PremiumGiveawayPaymentOptions
import io.xbot.tdlib.api.PremiumLimit
import io.xbot.tdlib.api.PremiumLimitType
import io.xbot.tdlib.api.PremiumSource
import io.xbot.tdlib.api.PremiumState
import io.xbot.tdlib.api.StarGiveawayPaymentOptions
import io.xbot.tdlib.api.Sticker
import io.xbot.tdlib.api.StorePaymentPurpose
import io.xbot.tdlib.api.StoreTransaction
import io.xbot.tdlib.api.UpdateSpeedLimitNotification
import io.xbot.tdlib.api.ViewPremiumFeature
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map

// Adapted from TelegramCore's Premium in TelegramEngine.Payments and GiftCodes.swift, over TDLib's Premium.
@Suppress("TooManyFunctions")
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class, binding = binding<PremiumRepository>())
@ContributesIntoSet(AccountScope::class, binding = binding<ManagedOperation>())
internal class DefaultPremiumRepository(
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val store: AccountStore,
    private val client: TdClient,
) : PremiumRepository,
    ManagedOperation {
    private val events = bufferedEvents<UpdateSpeedLimitNotification, SpeedLimitNotification> {
        SpeedLimitNotification(it.isUpload)
    }

    override val speedLimitNotifications: Flow<SpeedLimitNotification> = events.events

    override fun premiumState(): Flow<PremiumState?> = store.refreshedView({ it.notices.premiumState }) {
        client.request(GetPremiumState).onRight { premium ->
            store.dispatch(NoticesAction.PremiumStateLoaded(premium))
        }
    }

    override suspend fun getPremiumFeatures(source: PremiumSource?): Either<TelegramError, PremiumFeatures> =
        client.request(GetPremiumFeatures(source = source))

    override suspend fun getPremiumLimit(limitType: PremiumLimitType): Either<TelegramError, PremiumLimit> =
        client.request(GetPremiumLimit(limitType = limitType))

    override suspend fun getPremiumStickerExamples(): Either<TelegramError, List<Sticker>> =
        client.request(GetPremiumStickerExamples).map { it.stickers }

    override suspend fun getPremiumInfoSticker(monthCount: Int): Either<TelegramError, Sticker> =
        client.request(GetPremiumInfoSticker(monthCount = monthCount))

    override suspend fun viewPremiumFeature(feature: PremiumFeature): Either<TelegramError, Unit> =
        client.request(ViewPremiumFeature(feature = feature)).map { }

    override suspend fun clickPremiumSubscriptionButton(): Either<TelegramError, Unit> =
        client.request(ClickPremiumSubscriptionButton).map { }

    override suspend fun checkPremiumGiftCode(code: String): Either<TelegramError, PremiumGiftCodeInfo> =
        client.request(CheckPremiumGiftCode(code = code))

    override suspend fun applyPremiumGiftCode(code: String): Either<TelegramError, Unit> =
        client.request(ApplyPremiumGiftCode(code = code)).map { }

    override suspend fun launchPrepaidGiveaway(
        giveawayId: Long,
        parameters: GiveawayParameters,
        winnerCount: Int,
        starCount: Long,
    ): Either<TelegramError, Unit> = client.request(
        LaunchPrepaidGiveaway(
            giveawayId = giveawayId,
            parameters = parameters,
            winnerCount = winnerCount,
            starCount = starCount,
        ),
    ).map { }

    override suspend fun getGiveawayInfo(
        chatId: Long,
        messageId: Long,
    ): Either<TelegramError, GiveawayInfo> = client.request(GetGiveawayInfo(chatId = chatId, messageId = messageId))

    override suspend fun getPremiumGiveawayPaymentOptions(
        boostedChatId: Long,
    ): Either<TelegramError, PremiumGiveawayPaymentOptions> =
        client.request(GetPremiumGiveawayPaymentOptions(boostedChatId = boostedChatId))

    override suspend fun getStarGiveawayPaymentOptions(): Either<TelegramError, StarGiveawayPaymentOptions> =
        client.request(GetStarGiveawayPaymentOptions)

    override suspend fun canPurchaseFromStore(purpose: StorePaymentPurpose): Either<TelegramError, Unit> =
        client.request(CanPurchaseFromStore(purpose = purpose)).map { }

    override suspend fun assignStoreTransaction(
        transaction: StoreTransaction,
        purpose: StorePaymentPurpose,
    ): Either<TelegramError, Unit> =
        client.request(AssignStoreTransaction(transaction = transaction, purpose = purpose)).map { }

    override fun start() = events.follow(store, scope)
}
