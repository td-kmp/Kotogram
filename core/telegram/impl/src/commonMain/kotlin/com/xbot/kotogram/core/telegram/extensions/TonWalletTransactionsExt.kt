package com.xbot.kotogram.core.telegram.extensions

import io.xbot.tdlib.api.TonWalletTransactions

internal fun TonWalletTransactions.appending(next: TonWalletTransactions): TonWalletTransactions {
    val known = transactions.mapTo(HashSet()) { it.id }
    return next.copy(transactions = transactions + next.transactions.filter { it.id !in known })
}
