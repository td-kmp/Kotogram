package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.AffiliateProgramSortOrder
import io.xbot.tdlib.api.AffiliateType

internal data class FoundAffiliateProgramsKey(
    val affiliate: AffiliateType,
    val sortOrder: AffiliateProgramSortOrder,
)
