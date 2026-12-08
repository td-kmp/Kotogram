package com.xbot.kotogram.core.telegram.payments

import arrow.core.Either
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.me
import com.xbot.kotogram.core.telegram.extensions.offsetContext
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.GiftsForResaleKey
import com.xbot.kotogram.core.telegram.store.ReceivedGiftsKey
import com.xbot.kotogram.core.telegram.store.pinningGifts
import com.xbot.kotogram.core.telegram.store.reloadingReceivedGifts
import com.xbot.kotogram.core.telegram.store.replacingGift
import com.xbot.kotogram.core.telegram.store.savingGift
import com.xbot.kotogram.core.telegram.store.togglingGiftNotifications
import com.xbot.kotogram.core.telegram.store.withAvailableGifts
import com.xbot.kotogram.core.telegram.store.withoutGifts
import com.xbot.kotogram.core.telegram.store.withoutResaleGift
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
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
import io.xbot.tdlib.api.GetGiftUpgradePreview
import io.xbot.tdlib.api.GetGiftsForCrafting
import io.xbot.tdlib.api.GetPremiumGiftPaymentOptions
import io.xbot.tdlib.api.GetReceivedGift
import io.xbot.tdlib.api.GetReceivedGifts
import io.xbot.tdlib.api.GetUpgradedGift
import io.xbot.tdlib.api.GetUpgradedGiftEmojiStatuses
import io.xbot.tdlib.api.GetUpgradedGiftValueInfo
import io.xbot.tdlib.api.GetUpgradedGiftVariants
import io.xbot.tdlib.api.GiftForResale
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
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultStarGiftRepository(
    private val store: AccountStore,
    private val client: TdClient,
) : StarGiftRepository {
    override fun availableGifts(): Flow<List<AvailableGift>> = channelFlow {
        launch {
            client.request(GetAvailableGifts).onRight { found ->
                store.update { state -> state.copy(payments = state.payments.withAvailableGifts(found.gifts)) }
            }
        }
        store.state.map { it.payments.availableGifts }.distinctUntilChanged().collect { send(it) }
    }

    override fun receivedGiftsContext(
        ownerId: MessageSender,
        filter: ReceivedGiftsFilter,
    ): PagedContext<ReceivedGift, ReceivedGifts> = store.offsetContext(
        key = ReceivedGiftsKey(ownerId, filter),
        slots = { it.payments.receivedGifts },
        setSlots = { copy(payments = payments.copy(receivedGifts = it)) },
        load = { offset ->
            val request = GetReceivedGifts(
                ownerId = ownerId,
                collectionId = filter.collectionId,
                excludeUnsaved = filter.excludeUnsaved,
                excludeSaved = filter.excludeSaved,
                excludeUnlimited = filter.excludeUnlimited,
                excludeUpgradable = filter.excludeUpgradable,
                excludeNonUpgradable = filter.excludeNonUpgradable,
                excludeUpgraded = filter.excludeUpgraded,
                excludeWithoutColors = filter.excludeWithoutColors,
                excludeHosted = filter.excludeHosted,
                sortByPrice = filter.sortByPrice,
                offset = offset,
                limit = PAGE,
            )
            client.request(request)
        },
        items = ReceivedGifts::gifts,
        nextOffset = ReceivedGifts::nextOffset,
        identity = ReceivedGift::receivedGiftId,
        totalCount = ReceivedGifts::totalCount,
    )

    override fun giftsForCraftingContext(regularGiftId: Long): PagedContext<ReceivedGift, GiftsForCrafting> =
        store.offsetContext(
            key = regularGiftId,
            slots = { it.payments.giftsForCrafting },
            setSlots = { copy(payments = payments.copy(giftsForCrafting = it)) },
            load = { client.request(GetGiftsForCrafting(regularGiftId = regularGiftId, offset = it, limit = PAGE)) },
            items = GiftsForCrafting::gifts,
            nextOffset = GiftsForCrafting::nextOffset,
            identity = ReceivedGift::receivedGiftId,
            totalCount = GiftsForCrafting::totalCount,
        )

    override fun giftsForResaleContext(
        giftId: Long,
        order: GiftForResaleOrder,
        forCrafting: Boolean,
        forStars: Boolean,
        forGrams: Boolean,
        forFragment: Boolean,
        attributes: List<UpgradedGiftAttributeId>,
    ): PagedContext<GiftForResale, GiftsForResale> = store.offsetContext(
        key = GiftsForResaleKey(giftId, order, forCrafting, forStars, forGrams, forFragment, attributes),
        slots = { it.payments.giftsForResale },
        setSlots = { copy(payments = payments.copy(giftsForResale = it)) },
        load = { offset ->
            client.request(
                SearchGiftsForResale(
                    giftId = giftId,
                    order = order,
                    forCrafting = forCrafting,
                    forStars = forStars,
                    forGrams = forGrams,
                    forFragment = forFragment,
                    attributes = attributes,
                    offset = offset,
                    limit = PAGE,
                ),
            )
        },
        items = GiftsForResale::gifts,
        nextOffset = GiftsForResale::nextOffset,
        identity = { it.gift.name },
        totalCount = GiftsForResale::totalCount,
    )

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
    ).map { store.update { it.copy(payments = it.payments.reloadingReceivedGifts(ownerId)) } }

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
            store.update { it.copy(payments = it.payments.savingGift(receivedGiftId, isSaved)) }
        }

    override suspend fun setPinnedGifts(
        ownerId: MessageSender,
        receivedGiftIds: List<String>,
    ): Either<TelegramError, Unit> =
        client.request(SetPinnedGifts(ownerId = ownerId, receivedGiftIds = receivedGiftIds)).map {
            store.update { it.copy(payments = it.payments.pinningGifts(ownerId, receivedGiftIds)) }
        }

    override suspend fun sellGift(receivedGiftId: String): Either<TelegramError, Unit> =
        client.request(SellGift(receivedGiftId = receivedGiftId)).map {
            store.update { it.copy(payments = it.payments.withoutGifts([receivedGiftId])) }
        }

    override suspend fun deleteGift(receivedGiftId: String): Either<TelegramError, Unit> =
        client.request(DeleteGift(receivedGiftId = receivedGiftId)).map {
            store.update { it.copy(payments = it.payments.withoutGifts([receivedGiftId])) }
        }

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
    ).map { store.update { it.copy(payments = it.payments.reloadingReceivedGifts(ownerId)) } }

    override suspend fun craftGift(receivedGiftIds: List<String>): Either<TelegramError, CraftGiftResult> =
        client.request(CraftGift(receivedGiftIds = receivedGiftIds)).onRight { result ->
            if (result is CraftGiftResultSuccess) {
                store.update { it.copy(payments = it.payments.withoutGifts(receivedGiftIds)) }
                store.me?.let { me -> store.update { it.copy(payments = it.payments.reloadingReceivedGifts(me)) } }
            }
        }

    override suspend fun transferGift(
        receivedGiftId: String,
        newOwnerId: MessageSender,
        starCount: Long,
    ): Either<TelegramError, Unit> = client.request(
        TransferGift(receivedGiftId = receivedGiftId, newOwnerId = newOwnerId, starCount = starCount),
    ).map {
        store.update { it.copy(payments = it.payments.withoutGifts([receivedGiftId])) }
        store.update { it.copy(payments = it.payments.reloadingReceivedGifts(newOwnerId)) }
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
            store.update { it.copy(payments = it.payments.withoutResaleGift(giftName)) }
            store.update { it.copy(payments = it.payments.reloadingReceivedGifts(ownerId)) }
        }
    }

    override suspend fun setGiftSettings(settings: GiftSettings): Either<TelegramError, Unit> =
        client.request(SetGiftSettings(settings = settings)).map { }

    override suspend fun toggleChatGiftNotifications(
        chatId: Long,
        areEnabled: Boolean,
    ): Either<TelegramError, Unit> =
        client.request(ToggleChatGiftNotifications(chatId = chatId, areEnabled = areEnabled)).map {
            store.update { it.copy(payments = it.payments.togglingGiftNotifications(chatId, areEnabled)) }
        }

    private suspend fun refreshGift(
        receivedGiftId: String,
        updatedGiftId: String,
    ) {
        client.request(GetReceivedGift(receivedGiftId = updatedGiftId)).onRight { gift ->
            store.update { it.copy(payments = it.payments.replacingGift(receivedGiftId, gift)) }
        }
    }

    private companion object {
        const val PAGE = 50
    }
}
