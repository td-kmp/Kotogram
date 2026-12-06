package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.payments.ReceivedGiftsFilter
import io.xbot.tdlib.api.MessageSender

internal data class ReceivedGiftsKey(
    val ownerId: MessageSender,
    val filter: ReceivedGiftsFilter,
)
