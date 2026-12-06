package com.xbot.kotogram.core.telegram.extensions

import io.xbot.tdlib.api.StarTransactions

// Adapted from TelegramCore's StarsTransactionsContext: new transactions go on top, the loaded rest stays.
internal fun StarTransactions.prepending(first: StarTransactions): StarTransactions {
    val known = transactions.mapTo(HashSet()) { it.id }
    val fresh = first.transactions.filter { it.id !in known }
    return if (fresh.size == first.transactions.size) {
        first
    } else {
        copy(starAmount = first.starAmount, transactions = fresh + transactions)
    }
}

internal fun StarTransactions.appending(next: StarTransactions): StarTransactions {
    val known = transactions.mapTo(HashSet()) { it.id }
    return next.copy(transactions = transactions + next.transactions.filter { it.id !in known })
}
