package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.extensions.editing
import com.xbot.kotogram.core.telegram.extensions.reloading
import io.xbot.tdlib.api.TonConnectSession
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateTonWalletGaslessTransfersInfo
import io.xbot.tdlib.api.UpdateTonWalletState
import io.xbot.tdlib.api.UpdateTonWalletTonConnectSession
import io.xbot.tdlib.api.UpdateTonWalletTonConnectSessionDisconnectRequired

internal fun AccountState.reduceWallet(update: Update): AccountState {
    val reduced = wallet.reduce(update)
    return if (reduced === wallet) this else copy(wallet = reduced)
}

private fun WalletState.reduce(update: Update): WalletState = when (update) {
    is UpdateTonWalletTonConnectSessionDisconnectRequired -> update.let {
        copy(tonConnectSessionsToDisconnect = tonConnectSessionsToDisconnect.addingAll(it.sessionIds))
    }

    is UpdateTonWalletState -> update.let { copy(tonWalletState = it.state) }

    is UpdateTonWalletGaslessTransfersInfo -> update.let { copy(gaslessTransfersInfo = it.info) }

    is UpdateTonWalletTonConnectSession -> update.let { withSession(it.session) }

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

// Workaround: tdlib-kmp#18. An answer can land after a newer update, so it only fills what TDLib hasn't pushed.
internal fun WalletState.fillingTonConnectSessions(sessions: List<TonConnectSession>): WalletState =
    if (tonConnectSessions != null) this else copy(tonConnectSessions = sessions)

internal fun WalletState.disconnectingTonConnectSession(sessionId: Long): WalletState = copy(
    tonConnectSessions = tonConnectSessions?.filter {
        it.id !=
            sessionId
    },
)

internal fun WalletState.acknowledgingTonConnectDisconnects(sessionIds: Collection<Long>): WalletState {
    val left = tonConnectSessionsToDisconnect.removingAll(sessionIds)
    return if (left.size == tonConnectSessionsToDisconnect.size) this else copy(tonConnectSessionsToDisconnect = left)
}

internal fun WalletState.reloadingWalletTransactions(): WalletState = if (walletTransactions.isEmpty()) {
    this
} else {
    copy(walletTransactions = walletTransactions.editing { _, slot -> slot.reloading() })
}
