package com.xbot.kotogram.core.telegram.extensions

import io.xbot.tdlib.api.GiftsForCrafting

internal fun GiftsForCrafting.appending(next: GiftsForCrafting): GiftsForCrafting {
    val known = gifts.mapTo(HashSet()) { it.receivedGiftId }
    return next.copy(
        gifts = gifts + next.gifts.filter { it.receivedGiftId !in known },
        attributePersistenceProbabilities = attributePersistenceProbabilities,
    )
}

internal fun GiftsForCrafting.removing(receivedGiftIds: Collection<String>): GiftsForCrafting {
    val kept = gifts.filter { it.receivedGiftId !in receivedGiftIds }
    val removed = gifts.size - kept.size
    return if (removed == 0) this else copy(gifts = kept, totalCount = maxOf(0, totalCount - removed))
}
