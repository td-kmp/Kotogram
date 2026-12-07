package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.TonConnectSession
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateTonWalletGaslessTransfersInfo
import io.xbot.tdlib.api.UpdateTonWalletState
import io.xbot.tdlib.api.UpdateTonWalletTonConnectSession

internal object WalletReducer : SliceReducer<WalletState>(
    AccountState::wallet,
    { state, wallet -> state.copy(wallet = wallet) },
) {
    override fun reduce(
        slice: WalletState,
        update: Update,
    ): WalletState = when (update) {
        is UpdateTonWalletState -> slice.copy(tonWalletState = update.state)
        is UpdateTonWalletGaslessTransfersInfo -> slice.copy(gaslessTransfersInfo = update.info)
        is UpdateTonWalletTonConnectSession -> slice.withSession(update.session)
        else -> slice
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
