package com.xbot.kotogram.core.telegram.store

internal data class InviteLinkMembersKey(
    val chatId: Long,
    val inviteLink: String,
    val onlyWithExpiredSubscription: Boolean,
)
