package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.TonConnectSession
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateTonWalletGaslessTransfersInfo
import io.xbot.tdlib.api.UpdateTonWalletState
import io.xbot.tdlib.api.UpdateTonWalletTonConnectSession

internal object WalletReducer {
    fun reduce(
        state: AccountState,
        update: Update,
    ): AccountState {
        val wallet = state.wallet
        val reduced = when (update) {
            is UpdateTonWalletState -> wallet.copy(tonWalletState = update.state)
            is UpdateTonWalletGaslessTransfersInfo -> wallet.copy(gaslessTransfersInfo = update.info)
            is UpdateTonWalletTonConnectSession -> wallet.withSession(update.session)
            else -> wallet
        }
        return if (reduced === wallet) state else state.copy(wallet = reduced)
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
}
