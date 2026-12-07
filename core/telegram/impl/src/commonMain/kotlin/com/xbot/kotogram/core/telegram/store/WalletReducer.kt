package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.TonConnectSession
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateTonWalletGaslessTransfersInfo
import io.xbot.tdlib.api.UpdateTonWalletState
import io.xbot.tdlib.api.UpdateTonWalletTonConnectSession

internal val WalletReducer = reducer(AccountState::wallet, { copy(wallet = it) }) {
    on<TonConnectAction.SessionsLoaded> { copy(tonConnectSessions = it.sessions) }

    on<TonConnectAction.SessionDisconnected> { gone ->
        copy(
            tonConnectSessions = tonConnectSessions?.filter {
                it.id !=
                    gone.sessionId
            },
        )
    }

    on<UpdateTonWalletState> { copy(tonWalletState = it.state) }

    on<UpdateTonWalletGaslessTransfersInfo> { copy(gaslessTransfersInfo = it.info) }

    on<UpdateTonWalletTonConnectSession> { withSession(it.session) }
}

private fun WalletState.withSession(session: TonConnectSession): WalletState {
    val sessions = tonConnectSessions ?: return this
    val changed = if (sessions.any { it.id == session.id }) {
        sessions.map { if (it.id == session.id) session else it }
    } else {
        sessions + session
    }
    return copy(tonConnectSessions = changed)
}
