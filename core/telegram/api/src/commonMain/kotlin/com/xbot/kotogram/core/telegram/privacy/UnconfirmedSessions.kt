package com.xbot.kotogram.core.telegram.privacy

import io.xbot.tdlib.api.UnconfirmedSession

data class UnconfirmedSessions(
    val latest: UnconfirmedSession?,
    val count: Int,
)
