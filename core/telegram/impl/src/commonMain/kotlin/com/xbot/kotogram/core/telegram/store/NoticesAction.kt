package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.JsonValue
import io.xbot.tdlib.api.PremiumState

internal sealed interface NoticesAction : AccountAction {
    data class PremiumStateLoaded(
        val premiumState: PremiumState,
    ) : NoticesAction

    data class ApplicationConfigLoaded(
        val config: JsonValue,
    ) : NoticesAction
}
