package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.TransactionDirection

internal data class TonTransactionsKey(
    val direction: TransactionDirection?,
)
