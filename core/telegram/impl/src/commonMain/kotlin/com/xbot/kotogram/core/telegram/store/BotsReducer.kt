package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateAllowedBotUsernamePremiumSuffixes

internal object BotsReducer : SliceReducer<BotsState>(
    AccountState::bots,
    { state, bots -> state.copy(bots = bots) },
) {
    override fun reduce(
        slice: BotsState,
        update: Update,
    ): BotsState = when (update) {
        is UpdateAllowedBotUsernamePremiumSuffixes -> slice.copy(allowedUsernamePremiumSuffixes = update.suffixes)
        else -> slice
    }
}
