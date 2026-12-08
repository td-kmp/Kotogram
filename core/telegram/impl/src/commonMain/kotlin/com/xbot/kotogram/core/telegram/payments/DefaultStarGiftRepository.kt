package com.xbot.kotogram.core.telegram.payments

import arrow.core.Either
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorInsertPosition.AfterIdentity
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Batch
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Inserted
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Invalidate
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Patched
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Removed
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Updated
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.me
import com.xbot.kotogram.core.telegram.extensions.offsetContext
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.paging.ListChange
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.GiftsAction
import com.xbot.kotogram.core.telegram.store.PaymentsAction
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ForScope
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
import kotlinx.coroutines.CoroutineScope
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
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val client: TdClient,
) : StarGiftRepository {
    override fun availableGifts(): Flow<List<AvailableGift>> = channelFlow {
        launch {
            client.request(GetAvailableGifts).onRight { found ->
                store.dispatch(PaymentsAction.AvailableGiftsLoaded(found.gifts))
            }
        }
        store.state.map { it.payments.availableGifts }.distinctUntilChanged().collect { send(it) }
    }

    override fun receivedGiftsContext(
        ownerId: MessageSender,
        filter: ReceivedGiftsFilter,
    ): PagedContext<ReceivedGift, ReceivedGifts> = store.offsetContext(
        scope = scope,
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
    ) {
        on<GiftsAction.OwnerChanged> { changed ->
            val isThisList = changed.collectionId == null || changed.collectionId == filter.collectionId
            if (changed.ownerId == ownerId && isThisList) Invalidate else null
        }
        on<GiftsAction.SavedChanged> { changed -> saving(changed, filter) }
        on<GiftsAction.Pinned> { pinned -> if (pinned.ownerId == ownerId) pinning(pinned.receivedGiftIds) else null }
        on<GiftsAction.Gone> { gone -> removing(gone.receivedGiftIds) }
        onFirstPage<GiftsAction.NotificationsToggled> { toggled ->
            if (ownerId ==
                MessageSenderChat(toggled.chatId)
            ) copy(areNotificationsEnabled = toggled.areEnabled) else this
        }
        // Adapted from TelegramCore's ProfileGiftsContext.upgradeStarGift: the gift TDLib has now replaces the old one.
        on<GiftsAction.Replaced> { replaced ->
            val old = replaced.receivedGiftId
            val gift = replaced.gift
            when {
                old !in this -> null
                filter.excludeUpgraded && gift.gift is SentGiftUpgraded -> Removed(old)
                gift.receivedGiftId == old -> Updated(gift)
                else -> Batch([Inserted(gift, AfterIdentity(old)), Removed(old)])
            }
        }
    }

    override fun giftsForCraftingContext(regularGiftId: Long): PagedContext<ReceivedGift, GiftsForCrafting> =
        store.offsetContext(
            scope = scope,
            load = { client.request(GetGiftsForCrafting(regularGiftId = regularGiftId, offset = it, limit = PAGE)) },
            items = GiftsForCrafting::gifts,
            nextOffset = GiftsForCrafting::nextOffset,
            identity = ReceivedGift::receivedGiftId,
            totalCount = GiftsForCrafting::totalCount,
        ) {
            on<GiftsAction.Gone> { gone -> removing(gone.receivedGiftIds) }
        }

    override fun giftsForResaleContext(
        giftId: Long,
        order: GiftForResaleOrder,
        forCrafting: Boolean,
        forStars: Boolean,
        forGrams: Boolean,
        forFragment: Boolean,
        attributes: List<UpgradedGiftAttributeId>,
    ): PagedContext<GiftForResale, GiftsForResale> = store.offsetContext(
        scope = scope,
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
    ) {
        on<GiftsAction.ResaleBought> { if (it.giftName in this) Removed(it.giftName) else null }
    }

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
    ).map { store.dispatch(GiftsAction.OwnerChanged(ownerId)) }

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
            store.dispatch(GiftsAction.SavedChanged(receivedGiftId, isSaved))
        }

    override suspend fun setPinnedGifts(
        ownerId: MessageSender,
        receivedGiftIds: List<String>,
    ): Either<TelegramError, Unit> =
        client.request(SetPinnedGifts(ownerId = ownerId, receivedGiftIds = receivedGiftIds)).map {
            store.dispatch(GiftsAction.Pinned(ownerId, receivedGiftIds))
        }

    override suspend fun sellGift(receivedGiftId: String): Either<TelegramError, Unit> =
        client.request(SellGift(receivedGiftId = receivedGiftId)).map {
            store.dispatch(GiftsAction.Gone([receivedGiftId]))
        }

    override suspend fun deleteGift(receivedGiftId: String): Either<TelegramError, Unit> =
        client.request(DeleteGift(receivedGiftId = receivedGiftId)).map {
            store.dispatch(GiftsAction.Gone([receivedGiftId]))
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
    ).map { store.dispatch(GiftsAction.OwnerChanged(ownerId)) }

    override suspend fun craftGift(receivedGiftIds: List<String>): Either<TelegramError, CraftGiftResult> =
        client.request(CraftGift(receivedGiftIds = receivedGiftIds)).onRight { result ->
            if (result is CraftGiftResultSuccess) {
                store.dispatch(GiftsAction.Gone(receivedGiftIds))
                store.me?.let { store.dispatch(GiftsAction.OwnerChanged(it)) }
            }
        }

    override suspend fun transferGift(
        receivedGiftId: String,
        newOwnerId: MessageSender,
        starCount: Long,
    ): Either<TelegramError, Unit> = client.request(
        TransferGift(receivedGiftId = receivedGiftId, newOwnerId = newOwnerId, starCount = starCount),
    ).map {
        store.dispatch(GiftsAction.Gone([receivedGiftId]))
        store.dispatch(GiftsAction.OwnerChanged(newOwnerId))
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
            store.dispatch(GiftsAction.ResaleBought(giftName))
            store.dispatch(GiftsAction.OwnerChanged(ownerId))
        }
    }

    override suspend fun setGiftSettings(settings: GiftSettings): Either<TelegramError, Unit> =
        client.request(SetGiftSettings(settings = settings)).map { }

    override suspend fun toggleChatGiftNotifications(
        chatId: Long,
        areEnabled: Boolean,
    ): Either<TelegramError, Unit> =
        client.request(ToggleChatGiftNotifications(chatId = chatId, areEnabled = areEnabled)).map {
            store.dispatch(GiftsAction.NotificationsToggled(chatId, areEnabled))
        }

    private suspend fun refreshGift(
        receivedGiftId: String,
        updatedGiftId: String,
    ) {
        client.request(GetReceivedGift(receivedGiftId = updatedGiftId)).onRight { gift ->
            store.dispatch(GiftsAction.Replaced(receivedGiftId, gift))
        }
    }

    private fun ListChange<ReceivedGift, *, String>.removing(receivedGiftIds: Collection<String>) =
        receivedGiftIds.filter { it in this }.takeIf { it.isNotEmpty() }?.let { gone -> Batch(gone.map(::Removed)) }

    // Adapted from TelegramCore's ProfileGiftsContext.updateStarGiftAddedToProfile: a hidden pinned gift goes by its date.
    private fun ListChange<ReceivedGift, *, String>.saving(
        changed: GiftsAction.SavedChanged,
        filter: ReceivedGiftsFilter,
    ): CursorReactiveEvent<ReceivedGift, String>? {
        val id = changed.receivedGiftId
        val gift = this[id] ?: return null
        val pinned = items.filter { it.isPinned && it.receivedGiftId != id }
        return when {
            if (changed.isSaved) filter.excludeSaved else filter.excludeUnsaved -> Removed(id)

            changed.isSaved || !gift.isPinned -> Updated(gift.copy(isSaved = changed.isSaved))

            else -> arranging(
                pinned +
                    (items - pinned).map {
                        if (it ===
                            gift
                        ) it.copy(isSaved = false, isPinned = false) else it
                    }.sortedByDescending { it.date },
            )
        }
    }

    // Adapted from TelegramCore's ProfileGiftsContext.updatePinnedToTopStarGifts: the pinned ones first, the rest by date.
    private fun ListChange<ReceivedGift, *, String>.pinning(
        receivedGiftIds: List<String>,
    ): CursorReactiveEvent<ReceivedGift, String>? {
        val pinned = receivedGiftIds.mapNotNull(::get).map { it.copy(isPinned = true, isSaved = true) }
        val rest = items.filter { it.receivedGiftId !in receivedGiftIds }.map { it.copy(isPinned = false) }
        return arranging(pinned + rest.sortedByDescending { it.date })
    }

    private companion object {
        const val PAGE = 50
    }
}
