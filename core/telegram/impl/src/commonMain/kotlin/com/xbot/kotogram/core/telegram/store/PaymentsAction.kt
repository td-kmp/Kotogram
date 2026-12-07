package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.AvailableGift
import io.xbot.tdlib.api.GiftAuctionState

internal sealed interface PaymentsAction : AccountAction {
    data class AvailableGiftsLoaded(
        val gifts: List<AvailableGift>,
    ) : PaymentsAction

    data class GiftAuctionLoaded(
        val state: GiftAuctionState,
    ) : PaymentsAction
}
