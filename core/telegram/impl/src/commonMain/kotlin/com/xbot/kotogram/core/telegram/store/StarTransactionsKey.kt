package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.TransactionDirection

internal data class StarTransactionsKey(
    val ownerId: MessageSender,
    val subscriptionId: String,
    val direction: TransactionDirection?,
)
