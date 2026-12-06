package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateAllowedBotUsernamePremiumSuffixes

internal object BotsReducer {
    fun reduce(
        state: AccountState,
        update: Update,
    ): AccountState = when (update) {
        is UpdateAllowedBotUsernamePremiumSuffixes -> {
            state.copy(bots = state.bots.copy(allowedUsernamePremiumSuffixes = update.suffixes))
        }

        else -> state
    }
}
