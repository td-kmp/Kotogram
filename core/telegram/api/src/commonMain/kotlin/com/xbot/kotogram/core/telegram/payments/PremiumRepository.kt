package com.xbot.kotogram.core.telegram.payments

import arrow.core.Either
import com.xbot.kotogram.core.telegram.Loadable
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.GiveawayInfo
import io.xbot.tdlib.api.GiveawayParameters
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
import kotlinx.coroutines.flow.Flow

@Suppress("TooManyFunctions")
interface PremiumRepository {
    val speedLimitNotification: Flow<SpeedLimitNotification?>

    fun acknowledgeSpeedLimitNotification()

    fun premiumState(): Flow<Loadable<PremiumState>>

    suspend fun getPremiumFeatures(source: PremiumSource?): Either<TelegramError, PremiumFeatures>

    suspend fun getPremiumLimit(limitType: PremiumLimitType): Either<TelegramError, PremiumLimit>

    suspend fun getPremiumStickerExamples(): Either<TelegramError, List<Sticker>>

    suspend fun getPremiumInfoSticker(monthCount: Int): Either<TelegramError, Sticker>

    suspend fun viewPremiumFeature(feature: PremiumFeature): Either<TelegramError, Unit>

    suspend fun clickPremiumSubscriptionButton(): Either<TelegramError, Unit>

    suspend fun checkPremiumGiftCode(code: String): Either<TelegramError, PremiumGiftCodeInfo>

    suspend fun applyPremiumGiftCode(code: String): Either<TelegramError, Unit>

    suspend fun launchPrepaidGiveaway(
        giveawayId: Long,
        parameters: GiveawayParameters,
        winnerCount: Int,
        starCount: Long,
    ): Either<TelegramError, Unit>

    suspend fun getGiveawayInfo(
        chatId: Long,
        messageId: Long,
    ): Either<TelegramError, GiveawayInfo>

    suspend fun getPremiumGiveawayPaymentOptions(
        boostedChatId: Long,
    ): Either<TelegramError, PremiumGiveawayPaymentOptions>

    suspend fun getStarGiveawayPaymentOptions(): Either<TelegramError, StarGiveawayPaymentOptions>

    suspend fun canPurchaseFromStore(purpose: StorePaymentPurpose): Either<TelegramError, Unit>

    suspend fun assignStoreTransaction(
        transaction: StoreTransaction,
        purpose: StorePaymentPurpose,
    ): Either<TelegramError, Unit>
}
