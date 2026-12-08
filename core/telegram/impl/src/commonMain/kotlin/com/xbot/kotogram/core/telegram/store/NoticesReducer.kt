package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.notices.FreezeState
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateAgeVerificationParameters
import io.xbot.tdlib.api.UpdateFreezeState
import io.xbot.tdlib.api.UpdateSuggestedActions

internal fun AccountState.reduceNotices(action: Any): AccountState {
    val reduced = notices.reduce(action)
    return if (reduced === notices) this else copy(notices = reduced)
}

private fun NoticesState.reduce(action: Any): NoticesState = when (action) {
    is NoticesAction.PremiumStateLoaded -> action.let { copy(premiumState = it.premiumState) }

    is NoticesAction.ApplicationConfigLoaded -> action.let { copy(applicationConfig = it.config) }

    is UpdateSuggestedActions -> action.let { update ->
        val kept = suggestedActions - update.removedActions.toSet()
        copy(suggestedActions = kept + update.addedActions.filter { it !in kept })
    }

    is UpdateFreezeState -> action.let { update ->
        copy(
            freezeState = FreezeState(update.isFrozen, update.freezingDate, update.deletionDate, update.appealLink),
        )
    }

    is UpdateAgeVerificationParameters -> action.let { copy(ageVerificationParameters = it.parameters) }

    else -> this
}
