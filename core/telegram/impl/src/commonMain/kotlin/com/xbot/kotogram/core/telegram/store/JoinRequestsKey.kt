package com.xbot.kotogram.core.telegram.store

internal data class JoinRequestsKey(
    val chatId: Long,
    val inviteLink: String,
    val query: String,
)
