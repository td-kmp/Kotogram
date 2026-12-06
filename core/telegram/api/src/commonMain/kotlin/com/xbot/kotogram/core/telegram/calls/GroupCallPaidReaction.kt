package com.xbot.kotogram.core.telegram.calls

import io.xbot.tdlib.api.MessageSender

data class GroupCallPaidReaction(
    val groupCallId: Int,
    val senderId: MessageSender,
    val starCount: Long,
)
