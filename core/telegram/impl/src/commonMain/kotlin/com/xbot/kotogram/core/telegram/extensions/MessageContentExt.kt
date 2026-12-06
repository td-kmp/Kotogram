package com.xbot.kotogram.core.telegram.extensions

import io.xbot.tdlib.api.File
import io.xbot.tdlib.api.MessageAnimation
import io.xbot.tdlib.api.MessageAudio
import io.xbot.tdlib.api.MessageChatAddMembers
import io.xbot.tdlib.api.MessageChatDeleteMember
import io.xbot.tdlib.api.MessageContent
import io.xbot.tdlib.api.MessageDocument
import io.xbot.tdlib.api.MessageGiftedPremium
import io.xbot.tdlib.api.MessageInviteVideoChatParticipants
import io.xbot.tdlib.api.MessagePhoto
import io.xbot.tdlib.api.MessageSticker
import io.xbot.tdlib.api.MessageVideo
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

internal fun MessageContent.uploadedFile(): File? = when (this) {
    is MessagePhoto -> photo.sizes.maxByOrNull { it.width * it.height }?.photo
    is MessageVideo -> video.video
    is MessageDocument -> document.document
    is MessageAudio -> audio.audio
    is MessageAnimation -> animation.animation
    is MessageVoiceNote -> voiceNote.voice
    is MessageVideoNote -> videoNote.video
    is MessageSticker -> sticker.sticker
    else -> null
}
