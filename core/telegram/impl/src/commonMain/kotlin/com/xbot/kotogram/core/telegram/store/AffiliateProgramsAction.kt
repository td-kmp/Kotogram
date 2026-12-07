package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.AffiliateType
import io.xbot.tdlib.api.ConnectedAffiliateProgram

internal sealed interface AffiliateProgramsAction : AccountAction {
    data class Connected(
        val affiliate: AffiliateType,
        val program: ConnectedAffiliateProgram,
    ) : AffiliateProgramsAction

    data class Disconnected(
        val affiliate: AffiliateType,
        val url: String,
    ) : AffiliateProgramsAction
}
