package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateUnconfirmedSession
import io.xbot.tdlib.api.UpdateUserPrivacySettingRules

internal object PrivacyReducer {
    fun reduce(
        state: AccountState,
        update: Update,
    ): AccountState {
        val privacy = state.privacy
        val reduced = when (update) {
            is UpdateUserPrivacySettingRules -> privacy.copy(
                rules = privacy.rules.putting(update.setting, update.rules),
            )

            is UpdateUnconfirmedSession -> privacy.copy(unconfirmedSession = update)

            else -> return state
        }
        return state.copy(privacy = reduced)
    }
}
