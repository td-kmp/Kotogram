package com.xbot.kotogram.feature.chats.impl.extensions

import com.xbot.kotogram.core.designsystem.component.MessageIcon
import com.xbot.kotogram.core.designsystem.component.MessageStatus
import com.xbot.kotogram.core.designsystem.component.MessageThumbnailType
import com.xbot.kotogram.core.resources.MessageDescription
import com.xbot.kotogram.core.resources.MessageTextContext
import com.xbot.kotogram.core.resources.extensions.contentText
import com.xbot.kotogram.core.resources.extensions.serviceText
import com.xbot.kotogram.feature.chats.impl.screen.list.ChatPreview
import com.xbot.kotogram.feature.chats.impl.screen.list.ThumbnailModel
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.MessageAnimation
import io.xbot.tdlib.api.MessageAudio
import io.xbot.tdlib.api.MessageCall
import io.xbot.tdlib.api.MessageChecklist
import io.xbot.tdlib.api.MessageContent
import io.xbot.tdlib.api.MessageDocument
import io.xbot.tdlib.api.MessageForumTopicCreated
import io.xbot.tdlib.api.MessageForumTopicEdited
import io.xbot.tdlib.api.MessageGame
import io.xbot.tdlib.api.MessageGift
import io.xbot.tdlib.api.MessageGiftedPremium
import io.xbot.tdlib.api.MessageGiftedStars
import io.xbot.tdlib.api.MessageLiveLocation
import io.xbot.tdlib.api.MessageLocation
import io.xbot.tdlib.api.MessagePaidMedia
import io.xbot.tdlib.api.MessagePhoto
import io.xbot.tdlib.api.MessagePoll
import io.xbot.tdlib.api.MessageReplyToStory
import io.xbot.tdlib.api.MessageSendingStateFailed
import io.xbot.tdlib.api.MessageSendingStatePending
import io.xbot.tdlib.api.MessageUpgradedGift
import io.xbot.tdlib.api.MessageVenue
import io.xbot.tdlib.api.MessageVideo
import io.xbot.tdlib.api.MessageVideoNote
import io.xbot.tdlib.api.MessageVoiceNote
import io.xbot.tdlib.api.PaidMediaPhoto
import io.xbot.tdlib.api.PaidMediaPreview
import io.xbot.tdlib.api.PaidMediaVideo
import io.xbot.tdlib.api.Photo

internal fun Message.status(
    lastReadOutboxMessageId: Long,
    savedMessages: Boolean,
): MessageStatus? = when {
    !isOutgoing -> null
    sendingState is MessageSendingStatePending -> MessageStatus.Sending
    sendingState is MessageSendingStateFailed -> MessageStatus.Failed
    savedMessages -> null
    id <= lastReadOutboxMessageId -> MessageStatus.Read
    else -> MessageStatus.Sent
}

internal fun Message.toPreview(context: PreviewContext): ChatPreview.Message {
    val service = serviceText(
        MessageTextContext(
            sender = context.sender,
            isChannel = context.isChannel,
            isPrivate = context.isPrivate,
            users = context.users,
            myUserId = context.myUserId,
        ),
    )
    if (service != null) {
        return ChatPreview.Message(
            content = MessageDescription.Resource(service),
            icon = content.icon(this),
            hideAuthor = content !is MessageForumTopicCreated && content !is MessageForumTopicEdited,
        )
    }
    return ChatPreview.Message(
        content = contentText(context.hidesCode),
        icon = content.icon(this),
        thumbnails = if (context.showMedia && selfDestructType == null) content.thumbnails() else [],
        hideAuthor = content is MessageCall && context.isPrivate,
    )
}

private fun MessageContent.icon(message: Message): MessageIcon? = when {
    message.forwardInfo != null && message.importInfo == null -> MessageIcon.Forwarded

    message.replyTo is MessageReplyToStory -> MessageIcon.StoryReply

    this is MessageVoiceNote -> MessageIcon.VoiceMessage

    this is MessageAudio -> MessageIcon.Audio

    this is MessagePoll -> MessageIcon.Poll

    this is MessageChecklist -> MessageIcon.Todo

    this is MessageGame -> MessageIcon.Game

    this is MessageLocation || this is MessageVenue || this is MessageLiveLocation -> MessageIcon.Location

    this is MessageCall -> when {
        isVideo && message.isOutgoing -> MessageIcon.OutgoingVideoCall
        isVideo -> MessageIcon.IncomingVideoCall
        message.isOutgoing -> MessageIcon.OutgoingCall
        else -> MessageIcon.IncomingCall
    }

    this is MessageGift || this is MessageUpgradedGift || this is MessageGiftedPremium || this is MessageGiftedStars ->
        MessageIcon.Gift

    else -> null
}

@Suppress("CyclomaticComplexMethod")
private fun MessageContent.thumbnails(): List<ThumbnailModel> = when (this) {
    is MessagePhoto -> listOfNotNull(
        photo.preview()?.let {
            ThumbnailModel(it, MessageThumbnailType.Photo, hasSpoiler)
        },
    )

    is MessageVideo -> listOfNotNull(
        (video.thumbnail?.file ?: video.minithumbnail?.data)?.let {
            ThumbnailModel(it, MessageThumbnailType.Video, hasSpoiler)
        },
    )

    is MessageAnimation -> listOfNotNull(
        (animation.thumbnail?.file ?: animation.minithumbnail?.data)
            ?.let { ThumbnailModel(it, MessageThumbnailType.Video, hasSpoiler) },
    )

    is MessageVideoNote -> listOfNotNull(
        (videoNote.thumbnail?.file ?: videoNote.minithumbnail?.data)
            ?.let { ThumbnailModel(it, MessageThumbnailType.RoundVideo, spoiler = false) },
    )

    is MessageDocument -> listOfNotNull(
        (document.thumbnail?.file ?: document.minithumbnail?.data)
            ?.let { ThumbnailModel(it, MessageThumbnailType.Photo, spoiler = false) },
    )

    is MessagePaidMedia -> media.take(MAX_THUMBNAILS).mapNotNull { media ->
        when (media) {
            is PaidMediaPhoto -> media.photo.preview()?.let { ThumbnailModel(it, MessageThumbnailType.Photo, false) }

            is PaidMediaVideo -> media.video.thumbnail?.file?.let {
                ThumbnailModel(it, MessageThumbnailType.Video, false)
            }

            is PaidMediaPreview -> media.minithumbnail?.data?.let {
                val type = if (media.duration > 0) MessageThumbnailType.Video else MessageThumbnailType.Photo
                ThumbnailModel(it, type, true)
            }

            else -> null
        }
    }

    else -> []
}

private fun Photo.preview(): Any? = sizes.minByOrNull { it.width }?.photo ?: minithumbnail?.data

private const val MAX_THUMBNAILS = 3
