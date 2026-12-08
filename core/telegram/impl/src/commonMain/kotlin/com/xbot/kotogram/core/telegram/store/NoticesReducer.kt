package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.notices.FreezeState
import com.xbot.kotogram.core.telegram.payments.SpeedLimitNotification
import io.xbot.tdlib.api.JsonValue
import io.xbot.tdlib.api.PremiumState
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateAgeVerificationParameters
import io.xbot.tdlib.api.UpdateFreezeState
import io.xbot.tdlib.api.UpdateSpeedLimitNotification
import io.xbot.tdlib.api.UpdateSuggestedActions

internal fun AccountState.reduceNotices(update: Update): AccountState {
    val reduced = notices.reduce(update)
    return if (reduced === notices) this else copy(notices = reduced)
}

private fun NoticesState.reduce(update: Update): NoticesState = when (update) {
    is UpdateSpeedLimitNotification -> update.let { copy(speedLimitNotification = SpeedLimitNotification(it.isUpload)) }

    is UpdateSuggestedActions -> {
        val kept = suggestedActions - update.removedActions.toSet()
        copy(suggestedActions = kept + update.addedActions.filter { it !in kept })
    }

    is UpdateFreezeState -> {
        copy(
            freezeState = FreezeState(update.isFrozen, update.freezingDate, update.deletionDate, update.appealLink),
        )
    }

    is UpdateAgeVerificationParameters -> update.let { copy(ageVerificationParameters = it.parameters) }

    else -> this
}

internal fun NoticesState.withPremiumState(premiumState: PremiumState): NoticesState = copy(premiumState = premiumState)

internal fun NoticesState.withApplicationConfig(config: JsonValue): NoticesState = copy(applicationConfig = config)

internal fun NoticesState.acknowledgingSpeedLimitNotification(): NoticesState =
    if (speedLimitNotification == null) this else copy(speedLimitNotification = null)
