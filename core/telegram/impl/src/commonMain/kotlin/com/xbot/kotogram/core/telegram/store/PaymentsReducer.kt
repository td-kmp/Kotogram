package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateActiveGiftAuctions
import io.xbot.tdlib.api.UpdateGiftAuctionState
import io.xbot.tdlib.api.UpdateOwnedStarCount

internal object PaymentsReducer {
    fun reduce(
        state: AccountState,
        update: Update,
    ): AccountState {
        val payments = state.payments
        val reduced = when (update) {
            is UpdateOwnedStarCount -> payments.copy(ownedStarCount = update.starAmount)

            is UpdateGiftAuctionState -> payments.copy(
                giftAuctionStates = payments.giftAuctionStates.putting(update.state.gift.id, update.state),
            )

            is UpdateActiveGiftAuctions -> payments.copy(
                giftAuctionStates = payments.giftAuctionStates.puttingAll(update.states.associateBy { it.gift.id }),
                activeGiftAuctions = update.states,
            )

            else -> return state
        }
        return state.copy(payments = reduced)
    }
}
