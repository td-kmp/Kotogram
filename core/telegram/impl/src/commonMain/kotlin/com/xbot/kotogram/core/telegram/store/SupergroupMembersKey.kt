package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.SupergroupMembersFilter

internal data class SupergroupMembersKey(
    val supergroupId: Long,
    val filter: SupergroupMembersFilter?,
)
