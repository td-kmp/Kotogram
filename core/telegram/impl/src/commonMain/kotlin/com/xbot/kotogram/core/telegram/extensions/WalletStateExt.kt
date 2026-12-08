package com.xbot.kotogram.core.telegram.extensions

import com.xbot.kotogram.core.telegram.store.WalletState

internal fun WalletState.reloadingWalletTransactions(): WalletState = if (walletTransactions.isEmpty()) {
    this
} else {
    copy(walletTransactions = walletTransactions.editing { _, slot -> slot.reloading() })
}
