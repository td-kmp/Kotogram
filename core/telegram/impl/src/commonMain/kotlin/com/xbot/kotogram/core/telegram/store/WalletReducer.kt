package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.TonConnectSession
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateTonWalletGaslessTransfersInfo
import io.xbot.tdlib.api.UpdateTonWalletState
import io.xbot.tdlib.api.UpdateTonWalletTonConnectSession

internal fun AccountState.reduceWallet(action: Any): AccountState {
    val reduced = wallet.reduce(action)
    return if (reduced === wallet) this else copy(wallet = reduced)
}

private fun WalletState.reduce(action: Any): WalletState = when (action) {
    is TonConnectAction.SessionsLoaded -> action.let { copy(tonConnectSessions = it.sessions) }

    is TonConnectAction.SessionDisconnected -> action.let { gone ->
        copy(
            tonConnectSessions = tonConnectSessions?.filter {
                it.id !=
                    gone.sessionId
            },
        )
    }

    is UpdateTonWalletState -> action.let { copy(tonWalletState = it.state) }

    is UpdateTonWalletGaslessTransfersInfo -> action.let { copy(gaslessTransfersInfo = it.info) }

    is UpdateTonWalletTonConnectSession -> action.let { withSession(it.session) }

    else -> this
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
