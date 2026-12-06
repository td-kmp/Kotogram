package com.xbot.kotogram.core.telegram.extensions

import io.xbot.tdlib.api.ReceivedGift
import io.xbot.tdlib.api.ReceivedGifts

internal fun ReceivedGifts.appending(next: ReceivedGifts): ReceivedGifts {
    val known = gifts.mapTo(HashSet()) { it.receivedGiftId }
    return next.copy(gifts = gifts + next.gifts.filter { it.receivedGiftId !in known })
}

internal fun ReceivedGifts.removing(receivedGiftIds: Collection<String>): ReceivedGifts {
    val kept = gifts.filter { it.receivedGiftId !in receivedGiftIds }
    val removed = gifts.size - kept.size
    return if (removed == 0) this else copy(gifts = kept, totalCount = maxOf(0, totalCount - removed))
}

internal fun ReceivedGifts.replacing(
    receivedGiftId: String,
    gift: ReceivedGift,
): ReceivedGifts = copy(gifts = gifts.map { if (it.receivedGiftId == receivedGiftId) gift else it })

// Adapted from TelegramCore's ProfileGiftsContext.updatePinnedToTopStarGifts: the pinned ones first, in their order.
internal fun ReceivedGifts.pinning(receivedGiftIds: List<String>): ReceivedGifts {
    val pinned = receivedGiftIds.mapNotNull { id ->
        gifts.firstOrNull { it.receivedGiftId == id }?.copy(isPinned = true)
    }
    val rest = gifts.filter { it.receivedGiftId !in receivedGiftIds }
        .map { if (it.isPinned) it.copy(isPinned = false) else it }
    return copy(gifts = pinned + rest)
}
