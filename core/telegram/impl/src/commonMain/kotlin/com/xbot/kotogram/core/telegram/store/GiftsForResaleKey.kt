package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.GiftForResaleOrder
import io.xbot.tdlib.api.UpgradedGiftAttributeId

internal data class GiftsForResaleKey(
    val giftId: Long,
    val order: GiftForResaleOrder,
    val forCrafting: Boolean,
    val forStars: Boolean,
    val forGrams: Boolean,
    val forFragment: Boolean,
    val attributes: List<UpgradedGiftAttributeId>,
)
