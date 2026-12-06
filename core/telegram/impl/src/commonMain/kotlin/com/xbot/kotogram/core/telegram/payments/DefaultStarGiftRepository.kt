package com.xbot.kotogram.core.telegram.payments

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.appending
import com.xbot.kotogram.core.telegram.extensions.pinning
import com.xbot.kotogram.core.telegram.extensions.removing
import com.xbot.kotogram.core.telegram.extensions.replacing
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.GiftsForResaleKey
import com.xbot.kotogram.core.telegram.store.PageLoader
import com.xbot.kotogram.core.telegram.store.ReceivedGiftsKey
import io.xbot.tdlib.api.AvailableGift
import io.xbot.tdlib.api.BuyGiftUpgrade
import io.xbot.tdlib.api.CanSendGift
import io.xbot.tdlib.api.CanSendGiftResult
import io.xbot.tdlib.api.CraftGift
import io.xbot.tdlib.api.CraftGiftResult
import io.xbot.tdlib.api.CraftGiftResultSuccess
import io.xbot.tdlib.api.DeleteGift
import io.xbot.tdlib.api.DropGiftOriginalDetails
import io.xbot.tdlib.api.EmojiStatuses
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.GetAvailableGifts
import io.xbot.tdlib.api.GetGiftChatThemes
import io.xbot.tdlib.api.GetGiftUpgradePreview
import io.xbot.tdlib.api.GetGiftsForCrafting
import io.xbot.tdlib.api.GetPremiumGiftPaymentOptions
import io.xbot.tdlib.api.GetReceivedGift
import io.xbot.tdlib.api.GetUpgradedGift
import io.xbot.tdlib.api.GetUpgradedGiftEmojiStatuses
import io.xbot.tdlib.api.GetUpgradedGiftValueInfo
import io.xbot.tdlib.api.GetUpgradedGiftVariants
import io.xbot.tdlib.api.GiftChatThemes
import io.xbot.tdlib.api.GiftForResaleOrder
import io.xbot.tdlib.api.GiftPremiumWithStars
import io.xbot.tdlib.api.GiftResalePrice
import io.xbot.tdlib.api.GiftResaleResult
import io.xbot.tdlib.api.GiftResaleResultOk
import io.xbot.tdlib.api.GiftSettings
import io.xbot.tdlib.api.GiftUpgradePreview
import io.xbot.tdlib.api.GiftUpgradeVariants
import io.xbot.tdlib.api.GiftsForCrafting
import io.xbot.tdlib.api.GiftsForResale
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.MessageSenderChat
import io.xbot.tdlib.api.MessageSenderUser
import io.xbot.tdlib.api.PremiumGiftPaymentOptions
import io.xbot.tdlib.api.ReceivedGift
import io.xbot.tdlib.api.ReceivedGifts
import io.xbot.tdlib.api.SearchGiftsForResale
import io.xbot.tdlib.api.SellGift
import io.xbot.tdlib.api.SendGift
import io.xbot.tdlib.api.SendResoldGift
import io.xbot.tdlib.api.SentGiftUpgraded
import io.xbot.tdlib.api.SetGiftResalePrice
import io.xbot.tdlib.api.SetGiftSettings
import io.xbot.tdlib.api.SetPinnedGifts
import io.xbot.tdlib.api.SetUpgradedGiftColors
import io.xbot.tdlib.api.ToggleChatGiftNotifications
import io.xbot.tdlib.api.ToggleGiftIsSaved
import io.xbot.tdlib.api.TransferGift
import io.xbot.tdlib.api.UpgradeGift
import io.xbot.tdlib.api.UpgradeGiftResult
import io.xbot.tdlib.api.UpgradedGift
import io.xbot.tdlib.api.UpgradedGiftAttributeId
import io.xbot.tdlib.api.UpgradedGiftValueInfo
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Adapted from TelegramCore's StarGifts: the gift list, ProfileGiftsContext, ResaleGiftsContext and CraftGiftsContext.
@Suppress("TooManyFunctions")
internal class DefaultStarGiftRepository(
    private val store: AccountStore,
    private val client: TdClient,
    lists: ReceivedGiftLists,
) : StarGiftRepository {
    private val received = lists.pages

    private val resale = PageLoader(
        store = store,
        pages = { it.payments.giftsForResale },
        withPages = { state, pages -> state.copy(payments = state.payments.copy(giftsForResale = pages)) },
        nextOffset = GiftsForResale::nextOffset,
        appending = GiftsForResale::appending,
    ) { key, offset ->
        val request = SearchGiftsForResale(
            giftId = key.giftId,
            order = key.order,
            forCrafting = key.forCrafting,
            forStars = key.forStars,
            forGrams = key.forGrams,
            forFragment = key.forFragment,
            attributes = key.attributes,
            offset = offset,
            limit = PAGE,
        )
        client.request(request)
    }

    private val crafting = PageLoader(
        store = store,
        pages = { it.payments.giftsForCrafting },
        withPages = { state, pages -> state.copy(payments = state.payments.copy(giftsForCrafting = pages)) },
        nextOffset = GiftsForCrafting::nextOffset,
        appending = GiftsForCrafting::appending,
    ) { regularGiftId, offset ->
        client.request(GetGiftsForCrafting(regularGiftId = regularGiftId, offset = offset, limit = PAGE))
    }

    override fun availableGifts(): Flow<List<AvailableGift>> = channelFlow {
        launch {
            client.request(GetAvailableGifts).onRight { found ->
                store.update { it.copy(payments = it.payments.copy(availableGifts = found.gifts)) }
            }
        }
        store.state.map { it.payments.availableGifts }.distinctUntilChanged().collect { send(it) }
    }

    override fun receivedGifts(
        ownerId: MessageSender,
        filter: ReceivedGiftsFilter,
    ): Flow<ReceivedGifts?> = received.view(ReceivedGiftsKey(ownerId, filter))

    override suspend fun loadMoreReceivedGifts(
        ownerId: MessageSender,
        filter: ReceivedGiftsFilter,
    ): Either<TelegramError, Boolean> = received.loadMore(ReceivedGiftsKey(ownerId, filter))

    override fun giftsForCrafting(regularGiftId: Long): Flow<GiftsForCrafting?> = crafting.view(regularGiftId)

    override suspend fun loadMoreGiftsForCrafting(regularGiftId: Long): Either<TelegramError, Boolean> =
        crafting.loadMore(regularGiftId)

    override fun giftsForResale(
        giftId: Long,
        order: GiftForResaleOrder,
        forCrafting: Boolean,
        forStars: Boolean,
        forGrams: Boolean,
        forFragment: Boolean,
        attributes: List<UpgradedGiftAttributeId>,
    ): Flow<GiftsForResale?> =
        resale.view(GiftsForResaleKey(giftId, order, forCrafting, forStars, forGrams, forFragment, attributes))

    override suspend fun loadMoreGiftsForResale(
        giftId: Long,
        order: GiftForResaleOrder,
        forCrafting: Boolean,
        forStars: Boolean,
        forGrams: Boolean,
        forFragment: Boolean,
        attributes: List<UpgradedGiftAttributeId>,
    ): Either<TelegramError, Boolean> =
        resale.loadMore(GiftsForResaleKey(giftId, order, forCrafting, forStars, forGrams, forFragment, attributes))

    override suspend fun canSendGift(giftId: Long): Either<TelegramError, CanSendGiftResult> =
        client.request(CanSendGift(giftId = giftId))

    override suspend fun sendGift(
        giftId: Long,
        ownerId: MessageSender,
        text: FormattedText,
        isPrivate: Boolean,
        payForUpgrade: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        SendGift(giftId = giftId, ownerId = ownerId, text = text, isPrivate = isPrivate, payForUpgrade = payForUpgrade),
    ).map { received.refresh { it.ownerId == ownerId } }

    override suspend fun giftPremiumWithStars(
        userId: Long,
        starCount: Long,
        monthCount: Int,
        text: FormattedText,
    ): Either<TelegramError, Unit> = client.request(
        GiftPremiumWithStars(userId = userId, starCount = starCount, monthCount = monthCount, text = text),
    ).map { }

    override suspend fun getPremiumGiftPaymentOptions(): Either<TelegramError, PremiumGiftPaymentOptions> =
        client.request(GetPremiumGiftPaymentOptions)

    override suspend fun getReceivedGift(receivedGiftId: String): Either<TelegramError, ReceivedGift> =
        client.request(GetReceivedGift(receivedGiftId = receivedGiftId))

    override suspend fun toggleGiftIsSaved(
        receivedGiftId: String,
        isSaved: Boolean,
    ): Either<TelegramError, Unit> =
        client.request(ToggleGiftIsSaved(receivedGiftId = receivedGiftId, isSaved = isSaved)).map {
            received.edit { key, page ->
                val leaves = if (isSaved) key.filter.excludeSaved else key.filter.excludeUnsaved
                val gift = page.gifts.firstOrNull { it.receivedGiftId == receivedGiftId }
                when {
                    leaves -> page.removing(setOf(receivedGiftId))
                    gift == null -> page
                    else -> page.replacing(receivedGiftId, gift.copy(isSaved = isSaved))
                }
            }
        }

    override suspend fun setPinnedGifts(
        ownerId: MessageSender,
        receivedGiftIds: List<String>,
    ): Either<TelegramError, Unit> =
        client.request(SetPinnedGifts(ownerId = ownerId, receivedGiftIds = receivedGiftIds)).map {
            received.edit { key, page -> if (key.ownerId == ownerId) page.pinning(receivedGiftIds) else page }
        }

    override suspend fun sellGift(receivedGiftId: String): Either<TelegramError, Unit> =
        client.request(SellGift(receivedGiftId = receivedGiftId)).map { removeGifts(setOf(receivedGiftId)) }

    override suspend fun deleteGift(receivedGiftId: String): Either<TelegramError, Unit> =
        client.request(DeleteGift(receivedGiftId = receivedGiftId)).map { removeGifts(setOf(receivedGiftId)) }

    override suspend fun getGiftUpgradePreview(regularGiftId: Long): Either<TelegramError, GiftUpgradePreview> =
        client.request(GetGiftUpgradePreview(regularGiftId = regularGiftId))

    override suspend fun getUpgradedGiftVariants(
        regularGiftId: Long,
        returnUpgradeModels: Boolean,
        returnCraftModels: Boolean,
    ): Either<TelegramError, GiftUpgradeVariants> = client.request(
        GetUpgradedGiftVariants(
            regularGiftId = regularGiftId,
            returnUpgradeModels = returnUpgradeModels,
            returnCraftModels = returnCraftModels,
        ),
    )

    override suspend fun upgradeGift(
        receivedGiftId: String,
        keepOriginalDetails: Boolean,
        starCount: Long,
    ): Either<TelegramError, UpgradeGiftResult> = client.request(
        UpgradeGift(receivedGiftId = receivedGiftId, keepOriginalDetails = keepOriginalDetails, starCount = starCount),
    ).onRight { refreshGift(receivedGiftId, it.receivedGiftId) }

    override suspend fun buyGiftUpgrade(
        ownerId: MessageSender,
        prepaidUpgradeHash: String,
        starCount: Long,
    ): Either<TelegramError, Unit> = client.request(
        BuyGiftUpgrade(ownerId = ownerId, prepaidUpgradeHash = prepaidUpgradeHash, starCount = starCount),
    ).map { received.refresh { it.ownerId == ownerId } }

    override suspend fun craftGift(receivedGiftIds: List<String>): Either<TelegramError, CraftGiftResult> =
        client.request(CraftGift(receivedGiftIds = receivedGiftIds)).onRight { result ->
            if (result is CraftGiftResultSuccess) {
                removeGifts(receivedGiftIds)
                crafting.edit { _, page -> page.removing(receivedGiftIds) }
                me()?.let { owner -> received.refresh { it.ownerId == owner } }
            }
        }

    override suspend fun transferGift(
        receivedGiftId: String,
        newOwnerId: MessageSender,
        starCount: Long,
    ): Either<TelegramError, Unit> = client.request(
        TransferGift(receivedGiftId = receivedGiftId, newOwnerId = newOwnerId, starCount = starCount),
    ).map {
        removeGifts(setOf(receivedGiftId))
        received.refresh { it.ownerId == newOwnerId }
    }

    override suspend fun dropGiftOriginalDetails(
        receivedGiftId: String,
        starCount: Long,
    ): Either<TelegramError, Unit> =
        client.request(DropGiftOriginalDetails(receivedGiftId = receivedGiftId, starCount = starCount)).map {
            refreshGift(receivedGiftId, receivedGiftId)
        }

    override suspend fun getUpgradedGift(name: String): Either<TelegramError, UpgradedGift> =
        client.request(GetUpgradedGift(name = name))

    override suspend fun getUpgradedGiftValueInfo(name: String): Either<TelegramError, UpgradedGiftValueInfo> =
        client.request(GetUpgradedGiftValueInfo(name = name))

    override suspend fun setUpgradedGiftColors(upgradedGiftColorsId: Long): Either<TelegramError, Unit> =
        client.request(SetUpgradedGiftColors(upgradedGiftColorsId = upgradedGiftColorsId)).map { }

    override suspend fun getUpgradedGiftEmojiStatuses(): Either<TelegramError, EmojiStatuses> =
        client.request(GetUpgradedGiftEmojiStatuses)

    override suspend fun getGiftChatThemes(
        offset: String,
        limit: Int,
    ): Either<TelegramError, GiftChatThemes> = client.request(GetGiftChatThemes(offset = offset, limit = limit))

    override suspend fun setGiftResalePrice(
        receivedGiftId: String,
        price: GiftResalePrice?,
    ): Either<TelegramError, Unit> =
        client.request(SetGiftResalePrice(receivedGiftId = receivedGiftId, price = price)).map {
            refreshGift(receivedGiftId, receivedGiftId)
        }

    override suspend fun sendResoldGift(
        giftName: String,
        ownerId: MessageSender,
        price: GiftResalePrice,
        text: FormattedText,
        isPrivate: Boolean,
    ): Either<TelegramError, GiftResaleResult> = client.request(
        SendResoldGift(giftName = giftName, ownerId = ownerId, price = price, text = text, isPrivate = isPrivate),
    ).onRight { result ->
        if (result is GiftResaleResultOk) {
            resale.edit { _, page -> page.removing(giftName) }
            received.refresh { it.ownerId == ownerId }
        }
    }

    override suspend fun setGiftSettings(settings: GiftSettings): Either<TelegramError, Unit> =
        client.request(SetGiftSettings(settings = settings)).map { }

    override suspend fun toggleChatGiftNotifications(
        chatId: Long,
        areEnabled: Boolean,
    ): Either<TelegramError, Unit> =
        client.request(ToggleChatGiftNotifications(chatId = chatId, areEnabled = areEnabled)).map {
            received.edit { key, page ->
                if (key.ownerId == MessageSenderChat(chatId = chatId)) {
                    page.copy(areNotificationsEnabled = areEnabled)
                } else {
                    page
                }
            }
        }

    // Adapted from TelegramCore's ProfileGiftsContext.upgradeStarGift: the gift TDLib has now replaces the old one.
    private suspend fun refreshGift(
        receivedGiftId: String,
        updatedGiftId: String,
    ) {
        client.request(GetReceivedGift(receivedGiftId = updatedGiftId)).onRight { gift ->
            received.edit { key, page ->
                if (key.filter.excludeUpgraded && gift.gift is SentGiftUpgraded) {
                    page.removing(setOf(receivedGiftId))
                } else {
                    page.replacing(receivedGiftId, gift)
                }
            }
        }
    }

    private fun removeGifts(receivedGiftIds: Collection<String>) =
        received.edit { _, page -> page.removing(receivedGiftIds) }

    private fun me(): MessageSender? =
        store.state.value.options.myUserId.takeIf { it != 0L }?.let { MessageSenderUser(userId = it) }

    private companion object {
        const val PAGE = 50
    }
}
