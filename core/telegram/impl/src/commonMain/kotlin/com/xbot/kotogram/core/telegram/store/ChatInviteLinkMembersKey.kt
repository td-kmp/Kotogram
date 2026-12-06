package com.xbot.kotogram.core.telegram.store

internal data class ChatInviteLinkMembersKey(
    val chatId: Long,
    val inviteLink: String,
    val onlyWithExpiredSubscription: Boolean,
)
