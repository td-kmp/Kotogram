package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.notices.FreezeState
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateAgeVerificationParameters
import io.xbot.tdlib.api.UpdateFreezeState
import io.xbot.tdlib.api.UpdateSuggestedActions

internal val NoticesReducer = reducer(AccountState::notices, { copy(notices = it) }) {
    on<NoticesAction.PremiumStateLoaded> { copy(premiumState = it.premiumState) }

    on<NoticesAction.ApplicationConfigLoaded> { copy(applicationConfig = it.config) }

    on<UpdateSuggestedActions> { update ->
        val kept = suggestedActions - update.removedActions.toSet()
        copy(suggestedActions = kept + update.addedActions.filter { it !in kept })
    }

    on<UpdateFreezeState> { update ->
        copy(
            freezeState = FreezeState(update.isFrozen, update.freezingDate, update.deletionDate, update.appealLink),
        )
    }

    on<UpdateAgeVerificationParameters> { copy(ageVerificationParameters = it.parameters) }
}
