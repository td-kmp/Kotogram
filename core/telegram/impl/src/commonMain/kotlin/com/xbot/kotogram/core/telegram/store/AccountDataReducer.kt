package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateAccentColors
import io.xbot.tdlib.api.UpdateProfileAccentColors
import io.xbot.tdlib.api.UpdateTermsOfService

internal object AccountDataReducer {
    fun reduce(
        state: AccountState,
        update: Update,
    ): AccountState {
        val data = state.accountData
        val reduced = when (update) {
            is UpdateAccentColors -> data.copy(accentColors = update)
            is UpdateProfileAccentColors -> data.copy(profileAccentColors = update)
            is UpdateTermsOfService -> data.copy(termsOfService = update)
            else -> return state
        }
        return state.copy(accountData = reduced)
    }
}
