package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateAccentColors
import io.xbot.tdlib.api.UpdateProfileAccentColors
import io.xbot.tdlib.api.UpdateTermsOfService

internal object AccountDataReducer : SliceReducer<AccountDataState>(
    AccountState::accountData,
    { state, accountData -> state.copy(accountData = accountData) },
) {
    override fun reduce(
        slice: AccountDataState,
        update: Update,
    ): AccountDataState = when (update) {
        is UpdateAccentColors -> slice.copy(accentColors = update)
        is UpdateProfileAccentColors -> slice.copy(profileAccentColors = update)
        is UpdateTermsOfService -> slice.copy(termsOfService = update)
        else -> slice
    }
}
