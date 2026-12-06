package com.xbot.kotogram.core.telegram.extensions

import io.xbot.tdlib.api.StarTransactions

internal fun StarTransactions.appending(next: StarTransactions): StarTransactions {
    val known = transactions.mapTo(HashSet()) { it.id }
    return next.copy(transactions = transactions + next.transactions.filter { it.id !in known })
}
