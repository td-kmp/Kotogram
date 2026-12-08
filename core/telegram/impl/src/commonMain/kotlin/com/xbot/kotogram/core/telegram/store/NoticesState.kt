package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.notices.FreezeState
import com.xbot.kotogram.core.telegram.payments.SpeedLimitNotification
import io.xbot.tdlib.api.AgeVerificationParameters
import io.xbot.tdlib.api.JsonValue
import io.xbot.tdlib.api.PremiumState
import io.xbot.tdlib.api.SuggestedAction

internal data class NoticesState(
    val suggestedActions: List<SuggestedAction> = [],
    val freezeState: FreezeState = FreezeState(),
    val ageVerificationParameters: AgeVerificationParameters? = null,
    val applicationConfig: JsonValue? = null,
    val premiumState: PremiumState? = null,
    val speedLimitNotification: SpeedLimitNotification? = null,
) : StoreState()
