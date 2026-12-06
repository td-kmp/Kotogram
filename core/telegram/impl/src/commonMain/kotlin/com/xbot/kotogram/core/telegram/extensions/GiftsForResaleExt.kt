package com.xbot.kotogram.core.telegram.extensions

import io.xbot.tdlib.api.GiftsForResale

// Adapted from TDLib's searchGiftsForResale: the models, symbols and backdrops come with the first page only.
internal fun GiftsForResale.appending(next: GiftsForResale): GiftsForResale {
    val known = gifts.mapTo(HashSet()) { it.gift.name }
    return next.copy(
        gifts = gifts + next.gifts.filter { it.gift.name !in known },
        models = models,
        symbols = symbols,
        backdrops = backdrops,
    )
}

internal fun GiftsForResale.removing(giftName: String): GiftsForResale {
    val kept = gifts.filter { it.gift.name != giftName }
    val removed = gifts.size - kept.size
    return if (removed == 0) this else copy(gifts = kept, totalCount = maxOf(0, totalCount - removed))
}
