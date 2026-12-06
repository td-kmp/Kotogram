package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.notices.FreezeState
import io.xbot.tdlib.api.AgeVerificationParameters
import io.xbot.tdlib.api.JsonValue
import io.xbot.tdlib.api.PremiumState
import io.xbot.tdlib.api.SuggestedAction

internal class NoticesState(
    val suggestedActions: List<SuggestedAction> = [],
    val freezeState: FreezeState = FreezeState(),
    val ageVerificationParameters: AgeVerificationParameters? = null,
    val applicationConfig: JsonValue? = null,
    val premiumState: PremiumState? = null,
) {
    fun copy(
        suggestedActions: List<SuggestedAction> = this.suggestedActions,
        freezeState: FreezeState = this.freezeState,
        ageVerificationParameters: AgeVerificationParameters? = this.ageVerificationParameters,
        applicationConfig: JsonValue? = this.applicationConfig,
        premiumState: PremiumState? = this.premiumState,
    ) = NoticesState(suggestedActions, freezeState, ageVerificationParameters, applicationConfig, premiumState)
}
