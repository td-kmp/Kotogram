package com.xbot.kotogram.core.telegram.payments

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.AvailableGift
import io.xbot.tdlib.api.CanSendGiftResult
import io.xbot.tdlib.api.CraftGiftResult
import io.xbot.tdlib.api.EmojiStatuses
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.GiftChatThemes
import io.xbot.tdlib.api.GiftForResaleOrder
import io.xbot.tdlib.api.GiftResalePrice
import io.xbot.tdlib.api.GiftResaleResult
import io.xbot.tdlib.api.GiftSettings
import io.xbot.tdlib.api.GiftUpgradePreview
import io.xbot.tdlib.api.GiftUpgradeVariants
import io.xbot.tdlib.api.GiftsForCrafting
import io.xbot.tdlib.api.GiftsForResale
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.PremiumGiftPaymentOptions
import io.xbot.tdlib.api.ReceivedGift
import io.xbot.tdlib.api.ReceivedGifts
import io.xbot.tdlib.api.UpgradeGiftResult
import io.xbot.tdlib.api.UpgradedGift
import io.xbot.tdlib.api.UpgradedGiftAttributeId
import io.xbot.tdlib.api.UpgradedGiftValueInfo
import kotlinx.coroutines.flow.Flow

@Suppress("TooManyFunctions")
interface StarGiftRepository {
    fun availableGifts(): Flow<List<AvailableGift>>

    fun receivedGifts(
        ownerId: MessageSender,
        filter: ReceivedGiftsFilter,
    ): Flow<ReceivedGifts?>

    suspend fun loadMoreReceivedGifts(
        ownerId: MessageSender,
        filter: ReceivedGiftsFilter,
    ): Either<TelegramError, Boolean>

    fun giftsForCrafting(regularGiftId: Long): Flow<GiftsForCrafting?>

    suspend fun loadMoreGiftsForCrafting(regularGiftId: Long): Either<TelegramError, Boolean>

    @Suppress("LongParameterList")
    fun giftsForResale(
        giftId: Long,
        order: GiftForResaleOrder,
        forCrafting: Boolean,
        forStars: Boolean,
        forGrams: Boolean,
        forFragment: Boolean,
        attributes: List<UpgradedGiftAttributeId>,
    ): Flow<GiftsForResale?>

    @Suppress("LongParameterList")
    suspend fun loadMoreGiftsForResale(
        giftId: Long,
        order: GiftForResaleOrder,
        forCrafting: Boolean,
        forStars: Boolean,
        forGrams: Boolean,
        forFragment: Boolean,
        attributes: List<UpgradedGiftAttributeId>,
    ): Either<TelegramError, Boolean>

    suspend fun canSendGift(giftId: Long): Either<TelegramError, CanSendGiftResult>

    suspend fun sendGift(
        giftId: Long,
        ownerId: MessageSender,
        text: FormattedText,
        isPrivate: Boolean,
        payForUpgrade: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun giftPremiumWithStars(
        userId: Long,
        starCount: Long,
        monthCount: Int,
        text: FormattedText,
    ): Either<TelegramError, Unit>

    suspend fun getPremiumGiftPaymentOptions(): Either<TelegramError, PremiumGiftPaymentOptions>

    suspend fun getReceivedGift(receivedGiftId: String): Either<TelegramError, ReceivedGift>

    suspend fun toggleGiftIsSaved(
        receivedGiftId: String,
        isSaved: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun setPinnedGifts(
        ownerId: MessageSender,
        receivedGiftIds: List<String>,
    ): Either<TelegramError, Unit>

    suspend fun sellGift(receivedGiftId: String): Either<TelegramError, Unit>

    suspend fun deleteGift(receivedGiftId: String): Either<TelegramError, Unit>

    suspend fun getGiftUpgradePreview(regularGiftId: Long): Either<TelegramError, GiftUpgradePreview>

    suspend fun getUpgradedGiftVariants(
        regularGiftId: Long,
        returnUpgradeModels: Boolean,
        returnCraftModels: Boolean,
    ): Either<TelegramError, GiftUpgradeVariants>

    suspend fun upgradeGift(
        receivedGiftId: String,
        keepOriginalDetails: Boolean,
        starCount: Long,
    ): Either<TelegramError, UpgradeGiftResult>

    suspend fun buyGiftUpgrade(
        ownerId: MessageSender,
        prepaidUpgradeHash: String,
        starCount: Long,
    ): Either<TelegramError, Unit>

    suspend fun craftGift(receivedGiftIds: List<String>): Either<TelegramError, CraftGiftResult>

    suspend fun transferGift(
        receivedGiftId: String,
        newOwnerId: MessageSender,
        starCount: Long,
    ): Either<TelegramError, Unit>

    suspend fun dropGiftOriginalDetails(
        receivedGiftId: String,
        starCount: Long,
    ): Either<TelegramError, Unit>

    suspend fun getUpgradedGift(name: String): Either<TelegramError, UpgradedGift>

    suspend fun getUpgradedGiftValueInfo(name: String): Either<TelegramError, UpgradedGiftValueInfo>

    suspend fun setUpgradedGiftColors(upgradedGiftColorsId: Long): Either<TelegramError, Unit>

    suspend fun getUpgradedGiftEmojiStatuses(): Either<TelegramError, EmojiStatuses>

    suspend fun getGiftChatThemes(
        offset: String,
        limit: Int,
    ): Either<TelegramError, GiftChatThemes>

    suspend fun setGiftResalePrice(
        receivedGiftId: String,
        price: GiftResalePrice?,
    ): Either<TelegramError, Unit>

    suspend fun sendResoldGift(
        giftName: String,
        ownerId: MessageSender,
        price: GiftResalePrice,
        text: FormattedText,
        isPrivate: Boolean,
    ): Either<TelegramError, GiftResaleResult>

    suspend fun setGiftSettings(settings: GiftSettings): Either<TelegramError, Unit>

    suspend fun toggleChatGiftNotifications(
        chatId: Long,
        areEnabled: Boolean,
    ): Either<TelegramError, Unit>
}
