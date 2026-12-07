package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Sessions

internal sealed interface SessionsAction : AccountAction {
    data class Loaded(
        val sessions: Sessions,
    ) : SessionsAction

    data class Terminated(
        val sessionId: Long,
    ) : SessionsAction

    data object OthersTerminated : SessionsAction

    data class Confirmed(
        val sessionId: Long,
    ) : SessionsAction

    data class CallsToggled(
        val sessionId: Long,
        val canAcceptCalls: Boolean,
    ) : SessionsAction

    data class SecretChatsToggled(
        val sessionId: Long,
        val canAcceptSecretChats: Boolean,
    ) : SessionsAction

    data class InactiveTtlSet(
        val inactiveSessionTtlDays: Int,
    ) : SessionsAction
}
