package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.notices.FreezeState
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateAgeVerificationParameters
import io.xbot.tdlib.api.UpdateFreezeState
import io.xbot.tdlib.api.UpdateSuggestedActions

internal object NoticesReducer {
    fun reduce(
        state: AccountState,
        update: Update,
    ): AccountState {
        val notices = state.notices
        val reduced = when (update) {
            is UpdateSuggestedActions -> {
                val kept = notices.suggestedActions - update.removedActions.toSet()
                notices.copy(suggestedActions = kept + update.addedActions.filter { it !in kept })
            }

            is UpdateFreezeState -> notices.copy(
                freezeState = FreezeState(update.isFrozen, update.freezingDate, update.deletionDate, update.appealLink),
            )

            is UpdateAgeVerificationParameters -> notices.copy(ageVerificationParameters = update.parameters)

            else -> return state
        }
        return state.copy(notices = reduced)
    }
}
