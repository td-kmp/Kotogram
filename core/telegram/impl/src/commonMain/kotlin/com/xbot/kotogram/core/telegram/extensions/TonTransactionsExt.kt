package com.xbot.kotogram.core.telegram.extensions

import io.xbot.tdlib.api.TonTransactions

internal fun TonTransactions.appending(next: TonTransactions): TonTransactions {
    val known = transactions.mapTo(HashSet()) { it.id }
    return next.copy(transactions = transactions + next.transactions.filter { it.id !in known })
}
