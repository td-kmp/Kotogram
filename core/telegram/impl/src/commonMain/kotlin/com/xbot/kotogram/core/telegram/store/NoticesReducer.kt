package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.notices.FreezeState
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateAgeVerificationParameters
import io.xbot.tdlib.api.UpdateFreezeState
import io.xbot.tdlib.api.UpdateSuggestedActions

internal object NoticesReducer : SliceReducer<NoticesState>(
    AccountState::notices,
    { state, notices -> state.copy(notices = notices) },
) {
    override fun reduce(
        slice: NoticesState,
        update: Update,
    ): NoticesState = when (update) {
        is UpdateSuggestedActions -> {
            val kept = slice.suggestedActions - update.removedActions.toSet()
            slice.copy(suggestedActions = kept + update.addedActions.filter { it !in kept })
        }

        is UpdateFreezeState -> slice.copy(
            freezeState = FreezeState(update.isFrozen, update.freezingDate, update.deletionDate, update.appealLink),
        )

        is UpdateAgeVerificationParameters -> slice.copy(ageVerificationParameters = update.parameters)

        else -> slice
    }
}
