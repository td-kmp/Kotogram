package com.xbot.kotogram.core.telegram.extensions

import com.xbot.kotogram.core.telegram.store.ListSlot
import com.xbot.kotogram.core.telegram.store.PaymentsState
import com.xbot.kotogram.core.telegram.store.ReceivedGiftsKey
import io.xbot.tdlib.api.AffiliateType
import io.xbot.tdlib.api.ConnectedAffiliateProgram
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.MessageSenderChat
import io.xbot.tdlib.api.ReceivedGift
import io.xbot.tdlib.api.ReceivedGifts
import io.xbot.tdlib.api.SentGiftUpgraded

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
