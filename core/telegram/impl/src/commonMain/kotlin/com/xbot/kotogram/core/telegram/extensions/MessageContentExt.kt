package com.xbot.kotogram.core.telegram.extensions

import io.xbot.tdlib.api.MessageChatAddMembers
import io.xbot.tdlib.api.MessageChatDeleteMember
import io.xbot.tdlib.api.MessageContent
import io.xbot.tdlib.api.MessageGiftedPremium
import io.xbot.tdlib.api.MessageInviteVideoChatParticipants
import io.xbot.tdlib.api.MessageVideoNote
import io.xbot.tdlib.api.MessageVoiceNote

internal fun MessageContent.opened(): MessageContent = when (this) {
    is MessageVoiceNote -> copy(isListened = true)
    is MessageVideoNote -> copy(isViewed = true)
    else -> this
}

internal fun MessageContent.mentionedUserIds(): List<Long> = when (this) {
    is MessageChatAddMembers -> memberUserIds
    is MessageChatDeleteMember -> [userId]
    is MessageInviteVideoChatParticipants -> userIds
    is MessageGiftedPremium -> [gifterUserId, receiverUserId]
    else -> []
}
