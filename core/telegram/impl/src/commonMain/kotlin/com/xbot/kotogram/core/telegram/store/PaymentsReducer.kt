package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateActiveGiftAuctions
import io.xbot.tdlib.api.UpdateGiftAuctionState
import io.xbot.tdlib.api.UpdateOwnedStarCount

internal object PaymentsReducer : SliceReducer<PaymentsState>(
    AccountState::payments,
    { state, payments -> state.copy(payments = payments) },
) {
    override fun reduce(
        slice: PaymentsState,
        update: Update,
    ): PaymentsState = when (update) {
        is UpdateOwnedStarCount -> slice.copy(ownedStarCount = update.starAmount)

        is UpdateGiftAuctionState -> slice.copy(
            giftAuctionStates = slice.giftAuctionStates.putting(update.state.gift.id, update.state),
        )

        is UpdateActiveGiftAuctions -> slice.copy(
            giftAuctionStates = slice.giftAuctionStates.puttingAll(update.states.associateBy { it.gift.id }),
            activeGiftAuctions = update.states,
        )

        else -> slice
    }
}
