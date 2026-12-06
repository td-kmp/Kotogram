package com.xbot.kotogram.core.telegram.store

internal data class ChatInviteLinksKey(
    val chatId: Long,
    val creatorUserId: Long,
    val isRevoked: Boolean,
)
