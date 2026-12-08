@file:Suppress("TooManyFunctions")

package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.extensions.editing
import com.xbot.kotogram.core.telegram.extensions.editingFirstPage
import com.xbot.kotogram.core.telegram.extensions.editingList
import com.xbot.kotogram.core.telegram.extensions.insertingFirst
import com.xbot.kotogram.core.telegram.extensions.reloading
import com.xbot.kotogram.core.telegram.extensions.removing
import com.xbot.kotogram.core.telegram.extensions.removingLoaded
import com.xbot.kotogram.core.telegram.extensions.removingMember
import com.xbot.kotogram.core.telegram.extensions.replacing
import io.xbot.tdlib.api.AffiliateType
import io.xbot.tdlib.api.AvailableGift
import io.xbot.tdlib.api.ConnectedAffiliateProgram
import io.xbot.tdlib.api.GiftAuctionState
import io.xbot.tdlib.api.GiftCollection
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.MessageSenderChat
import io.xbot.tdlib.api.ReceivedGift
import io.xbot.tdlib.api.ReceivedGifts
import io.xbot.tdlib.api.SentGiftUpgraded
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateActiveGiftAuctions
import io.xbot.tdlib.api.UpdateGiftAuctionState
import io.xbot.tdlib.api.UpdateOwnedStarCount

internal fun AccountState.reducePayments(update: Update): AccountState {
    val reduced = payments.reduce(update)
    return if (reduced === payments) this else copy(payments = reduced)
}

private fun PaymentsState.reduce(update: Update): PaymentsState = when (update) {
    is UpdateOwnedStarCount -> update.let { copy(ownedStarCount = it.starAmount) }

    is UpdateGiftAuctionState -> {
        copy(
            giftAuctionStates = giftAuctionStates.putting(update.state.gift.id, update.state),
        )
    }

    is UpdateActiveGiftAuctions -> {
        copy(
            giftAuctionStates = giftAuctionStates.puttingAll(update.states.associateBy { it.gift.id }),
            activeGiftAuctions = update.states,
        )
    }

    else -> this
}

private fun PaymentsState.editingCollections(
    ownerId: MessageSender,
    transform: (List<GiftCollection>) -> List<GiftCollection>,
): PaymentsState =
    copy(giftCollections = giftCollections.putting(ownerId, transform(giftCollections[ownerId].orEmpty())))

internal fun PaymentsState.withGiftCollections(
    ownerId: MessageSender,
    collections: List<GiftCollection>,
): PaymentsState = editingCollections(ownerId) { _ -> collections }

internal fun PaymentsState.addingGiftCollection(
    ownerId: MessageSender,
    collection: GiftCollection,
): PaymentsState = editingCollections(ownerId) {
    it +
        collection
}

internal fun PaymentsState.reorderingGiftCollections(
    ownerId: MessageSender,
    collectionIds: List<Int>,
): PaymentsState = editingCollections(ownerId) { collections ->
    val ordered = collectionIds.mapNotNull { id -> collections.firstOrNull { it.id == id } }
    ordered + collections.filter { it.id !in collectionIds }
}

internal fun PaymentsState.deletingGiftCollection(
    ownerId: MessageSender,
    collectionId: Int,
): PaymentsState = editingCollections(ownerId) { list ->
    list.filter {
        it.id !=
            collectionId
    }
}

internal fun PaymentsState.replacingGiftCollection(
    ownerId: MessageSender,
    collection: GiftCollection,
): PaymentsState = editingCollections(ownerId) { list ->
    list.map {
        if (it.id ==
            collection.id
        ) collection else it
    }
}

internal fun PaymentsState.withAvailableGifts(gifts: List<AvailableGift>): PaymentsState = copy(availableGifts = gifts)

// Workaround: tdlib-kmp#18. An answer can land after a newer update, so it only fills what TDLib hasn't pushed.
internal fun PaymentsState.fillingGiftAuction(state: GiftAuctionState): PaymentsState = if (state.gift.id in
    giftAuctionStates
) this else copy(giftAuctionStates = giftAuctionStates.putting(state.gift.id, state))

// Adapted from TelegramCore's EngineConnectedStarRefBotsContext.add: a connected program goes first.
internal fun PaymentsState.connectingAffiliateProgram(
    affiliate: AffiliateType,
    program: ConnectedAffiliateProgram,
): PaymentsState {
    val slot = connectedAffiliatePrograms[affiliate] ?: return this
    val connected = slot.editingList { insertingFirst(program) { it.url == program.url } }
    return copy(connectedAffiliatePrograms = connectedAffiliatePrograms.putting(affiliate, connected))
}

internal fun PaymentsState.disconnectingAffiliateProgram(
    affiliate: AffiliateType,
    url: String,
): PaymentsState {
    val slot = connectedAffiliatePrograms[affiliate] ?: return this
    val disconnected = slot.editingList { removingMember { it.url == url } }
    return copy(connectedAffiliatePrograms = connectedAffiliatePrograms.putting(affiliate, disconnected))
}

internal fun PaymentsState.reloadingReceivedGifts(
    ownerId: MessageSender,
    collectionId: Int? = null,
): PaymentsState = editingReceivedGifts { key, slot ->
    val isThisList = collectionId == null || key.filter.collectionId == collectionId
    if (key.ownerId == ownerId && isThisList) slot.reloading() else slot
}

// Adapted from TelegramCore's ProfileGiftsContext.updateStarGiftAddedToProfile: a hidden pinned gift goes by its date.
internal fun PaymentsState.savingGift(
    receivedGiftId: String,
    isSaved: Boolean,
): PaymentsState = editingReceivedGifts { key, slot ->
    slot.editingList {
        val gift = items.firstOrNull { it.receivedGiftId == receivedGiftId } ?: return@editingList this
        val pinned = items.filter { it.isPinned && it !== gift }
        when {
            if (isSaved) key.filter.excludeSaved else key.filter.excludeUnsaved ->
                removing { it === gift }

            isSaved || !gift.isPinned ->
                replacing({ it === gift }) { it.copy(isSaved = isSaved) }

            else -> copy(
                items = pinned + (items - pinned)
                    .map { if (it === gift) it.copy(isSaved = false, isPinned = false) else it }
                    .sortedByDescending { it.date },
            )
        }
    }
}

// Adapted from TelegramCore's ProfileGiftsContext.updatePinnedToTopStarGifts: the pinned gifts first, the rest by date.
internal fun PaymentsState.pinningGifts(
    ownerId: MessageSender,
    receivedGiftIds: List<String>,
): PaymentsState = editingReceivedGifts { key, slot ->
    if (key.ownerId != ownerId) {
        slot
    } else {
        slot.editingList {
            val pinned = receivedGiftIds.mapNotNull { id -> items.firstOrNull { it.receivedGiftId == id } }
            val rest = items.filter { it.receivedGiftId !in receivedGiftIds }.map { it.copy(isPinned = false) }
            copy(items = pinned.map { it.copy(isPinned = true, isSaved = true) } + rest.sortedByDescending { it.date })
        }
    }
}

internal fun PaymentsState.withoutGifts(receivedGiftIds: Collection<String>): PaymentsState {
    val received = receivedGifts.editing { _, slot ->
        slot.editingList { removingLoaded { it.receivedGiftId in receivedGiftIds } }
    }
    val crafting = giftsForCrafting.editing { _, slot ->
        slot.editingList { removingLoaded { it.receivedGiftId in receivedGiftIds } }
    }
    return if (received === receivedGifts && crafting === giftsForCrafting) {
        this
    } else {
        copy(receivedGifts = received, giftsForCrafting = crafting)
    }
}

internal fun PaymentsState.togglingGiftNotifications(
    chatId: Long,
    areEnabled: Boolean,
): PaymentsState = editingReceivedGifts { key, slot ->
    if (key.ownerId != MessageSenderChat(chatId)) {
        slot
    } else {
        slot.editingFirstPage {
            if (areNotificationsEnabled ==
                areEnabled
            ) this else copy(areNotificationsEnabled = areEnabled)
        }
    }
}

// Adapted from TelegramCore's ProfileGiftsContext.upgradeStarGift: the gift TDLib has now replaces the old one.
internal fun PaymentsState.replacingGift(
    receivedGiftId: String,
    gift: ReceivedGift,
): PaymentsState = editingReceivedGifts { key, slot ->
    slot.editingList {
        when {
            items.none { it.receivedGiftId == receivedGiftId } -> this

            key.filter.excludeUpgraded && gift.gift is SentGiftUpgraded -> removing {
                it.receivedGiftId ==
                    receivedGiftId
            }

            else -> replacing({ it.receivedGiftId == receivedGiftId }) { gift }
        }
    }
}

internal fun PaymentsState.withoutResaleGift(giftName: String): PaymentsState {
    val edited = giftsForResale.editing { _, slot -> slot.editingList { removingLoaded { it.gift.name == giftName } } }
    return if (edited === giftsForResale) this else copy(giftsForResale = edited)
}

private inline fun PaymentsState.editingReceivedGifts(
    edit: (ReceivedGiftsKey, ListSlot<ReceivedGift, ReceivedGifts>) -> ListSlot<ReceivedGift, ReceivedGifts>,
): PaymentsState {
    val edited = receivedGifts.editing(edit)
    return if (edited === receivedGifts) this else copy(receivedGifts = edited)
}

internal fun PaymentsState.cancelingStarSubscription(
    subscriptionId: String,
    isCanceled: Boolean,
): PaymentsState {
    val edited = starSubscriptions.editing { _, slot ->
        slot.editingList { replacing({ it.id == subscriptionId }) { it.copy(isCanceled = isCanceled) } }
    }
    return if (edited === starSubscriptions) this else copy(starSubscriptions = edited)
}
