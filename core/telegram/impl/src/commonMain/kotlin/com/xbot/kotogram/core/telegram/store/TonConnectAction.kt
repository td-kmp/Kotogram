package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.TonConnectSession

internal sealed interface TonConnectAction : AccountAction {
    data class SessionsLoaded(
        val sessions: List<TonConnectSession>,
    ) : TonConnectAction

    data class SessionDisconnected(
        val sessionId: Long,
    ) : TonConnectAction
}
