package com.xbot.kotogram.core.telegram.store

internal data class InviteLinksKey(
    val chatId: Long,
    val creatorUserId: Long,
    val isRevoked: Boolean,
)
