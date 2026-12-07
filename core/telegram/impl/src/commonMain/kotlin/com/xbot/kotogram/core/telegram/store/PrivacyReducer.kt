package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateUnconfirmedSession
import io.xbot.tdlib.api.UpdateUserPrivacySettingRules

internal object PrivacyReducer : SliceReducer<PrivacyState>(
    AccountState::privacy,
    { state, privacy -> state.copy(privacy = privacy) },
) {
    override fun reduce(
        slice: PrivacyState,
        update: Update,
    ): PrivacyState = when (update) {
        is UpdateUserPrivacySettingRules -> slice.copy(rules = slice.rules.putting(update.setting, update.rules))
        is UpdateUnconfirmedSession -> slice.copy(unconfirmedSession = update)
        else -> slice
    }
}
