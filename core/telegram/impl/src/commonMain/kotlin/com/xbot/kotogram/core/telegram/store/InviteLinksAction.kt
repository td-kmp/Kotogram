package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.ChatInviteLink

internal sealed interface InviteLinksAction : AccountAction {
    data class Changed(
        val chatId: Long,
        val links: List<ChatInviteLink>,
    ) : InviteLinksAction

    data class Reset(
        val chatId: Long,
    ) : InviteLinksAction

    data class RevokedDeleted(
        val chatId: Long,
        val inviteLink: String,
    ) : InviteLinksAction

    data class JoinRequestProcessed(
        val chatId: Long,
        val userId: Long,
    ) : InviteLinksAction

    data class JoinRequestsProcessed(
        val chatId: Long,
        val inviteLink: String,
    ) : InviteLinksAction
}
