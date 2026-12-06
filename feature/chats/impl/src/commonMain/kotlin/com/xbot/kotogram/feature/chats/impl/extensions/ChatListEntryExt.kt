package com.xbot.kotogram.feature.chats.impl.extensions

import com.xbot.kotogram.core.designsystem.component.AvatarIcon
import com.xbot.kotogram.core.designsystem.component.AvatarShape
import com.xbot.kotogram.core.designsystem.component.MessageStatus
import com.xbot.kotogram.core.designsystem.component.TypingAction
import com.xbot.kotogram.core.resources.MessageDescription
import com.xbot.kotogram.core.resources.MessageTextContext
import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.StringResource
import com.xbot.kotogram.core.resources.chat_list_instantvideo
import com.xbot.kotogram.core.resources.chat_list_voice
import com.xbot.kotogram.core.resources.chatlist_secretchat_created
import com.xbot.kotogram.core.resources.chatlist_secretchat_exkeys
import com.xbot.kotogram.core.resources.chatlist_secretchat_joined
import com.xbot.kotogram.core.resources.chatlist_secretchat_terminated
import com.xbot.kotogram.core.resources.chatlist_you
import com.xbot.kotogram.core.resources.extensions.fullName
import com.xbot.kotogram.core.telegram.messages.ChatListEntry
import com.xbot.kotogram.core.telegram.messages.ChatTyping
import com.xbot.kotogram.core.telegram.messages.ForumTopicEntry
import com.xbot.kotogram.core.telegram.messages.SpecialChat
import com.xbot.kotogram.feature.chats.impl.screen.list.AuthorName
import com.xbot.kotogram.feature.chats.impl.screen.list.AvatarBadgeModel
import com.xbot.kotogram.feature.chats.impl.screen.list.AvatarModel
import com.xbot.kotogram.feature.chats.impl.screen.list.ChatListRow
import com.xbot.kotogram.feature.chats.impl.screen.list.ChatPreview
import com.xbot.kotogram.feature.chats.impl.screen.list.RowTitle
import com.xbot.kotogram.feature.chats.impl.screen.list.StoriesModel
import com.xbot.kotogram.feature.chats.impl.screen.list.TagModel
import com.xbot.kotogram.feature.chats.impl.screen.list.TitleMarkModel
import com.xbot.kotogram.feature.chats.impl.screen.list.TopicIconModel
import com.xbot.kotogram.feature.chats.impl.screen.list.TopicModel
import com.xbot.kotogram.feature.chats.impl.screen.list.TypingKind
import com.xbot.kotogram.feature.chats.impl.screen.list.TypingModel
import io.xbot.tdlib.api.ActiveStoryStateLive
import io.xbot.tdlib.api.ActiveStoryStateRead
import io.xbot.tdlib.api.ActiveStoryStateUnread
import io.xbot.tdlib.api.Chat
import io.xbot.tdlib.api.ChatActionChoosingContact
import io.xbot.tdlib.api.ChatActionChoosingLocation
import io.xbot.tdlib.api.ChatActionChoosingSticker
import io.xbot.tdlib.api.ChatActionRecordingVideo
import io.xbot.tdlib.api.ChatActionRecordingVideoNote
import io.xbot.tdlib.api.ChatActionRecordingVoiceNote
import io.xbot.tdlib.api.ChatActionStartPlayingGame
import io.xbot.tdlib.api.ChatActionTyping
import io.xbot.tdlib.api.ChatActionUploadingDocument
import io.xbot.tdlib.api.ChatActionUploadingPhoto
import io.xbot.tdlib.api.ChatActionUploadingVideo
import io.xbot.tdlib.api.ChatActionUploadingVideoNote
import io.xbot.tdlib.api.ChatActionUploadingVoiceNote
import io.xbot.tdlib.api.ChatMemberStatusMember
import io.xbot.tdlib.api.ChatTypeBasicGroup
import io.xbot.tdlib.api.ChatTypePrivate
import io.xbot.tdlib.api.ChatTypeSecret
import io.xbot.tdlib.api.ChatTypeSupergroup
import io.xbot.tdlib.api.DraftMessage
import io.xbot.tdlib.api.DraftMessageContentText
import io.xbot.tdlib.api.DraftMessageContentVideoNote
import io.xbot.tdlib.api.DraftMessageContentVoiceNote
import io.xbot.tdlib.api.EmojiStatusTypeCustomEmoji
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.MessageOriginChannel
import io.xbot.tdlib.api.MessageOriginChat
import io.xbot.tdlib.api.MessageOriginHiddenUser
import io.xbot.tdlib.api.MessageOriginUser
import io.xbot.tdlib.api.MessageSendingStateFailed
import io.xbot.tdlib.api.MessageSendingStatePending
import io.xbot.tdlib.api.MessageText
import io.xbot.tdlib.api.SecretChatStateClosed
import io.xbot.tdlib.api.SecretChatStatePending
import io.xbot.tdlib.api.SecretChatStateReady
import io.xbot.tdlib.api.UserStatusOnline
import io.xbot.tdlib.api.UserTypeBot
import io.xbot.tdlib.api.UserTypeDeleted
import io.xbot.tdlib.api.UserTypeRegular
import io.xbot.tdlib.api.VerificationStatus
import kotlin.time.Clock

@Suppress("CyclomaticComplexMethod", "LongMethod")
internal fun ChatListEntry.toRow(): ChatListRow {
    val message = chat.lastMessage
    val draft = chat.draftMessage?.toPreview()
    val verification = user?.verificationStatus ?: supergroup?.verificationStatus
    val savedMessages = special == SavedMessages
    val deleted = user?.type is UserTypeDeleted
    val preview = draft ?: message?.let { messagePreview(it) } ?: secretChatPreview() ?: ChatPreview.Empty
    val settings = chat.notificationSettings
    val muteFor = if (settings.useDefaultMuteFor) scopeSettings?.muteFor ?: 0 else settings.muteFor
    val scamOrFake = verification?.isScam == true || verification?.isFake == true
    return ChatListRow(
        chatId = chat.id,
        title = when {
            savedMessages -> RowTitle.SavedMessages
            special == Replies -> RowTitle.Replies
            deleted -> RowTitle.DeletedAccount
            else -> RowTitle.Name(chat.title)
        },
        avatar = AvatarModel(
            photo = chat.photo?.small,
            thumbnail = chat.photo?.minithumbnail?.data,
            letters = chat.letters(),
            colorIndex = chat.accentColorId,
            icon = when {
                savedMessages -> AvatarIcon.SavedMessages
                special == Replies -> AvatarIcon.Replies
                deleted -> AvatarIcon.Deleted
                else -> null
            },
            shape = if (supergroup?.isForum == true) AvatarShape.RoundedRect else AvatarShape.Circle,
        ),
        stories = if (savedMessages) null else stories(),
        avatarBadge = avatarBadge(),
        mark = when {
            savedMessages -> null
            verification?.isVerified == true -> TitleMarkModel.Verified
            verification?.isScam == true -> TitleMarkModel.Scam
            verification?.isFake == true -> TitleMarkModel.Fake
            chat.emojiStatus == null && user?.isPremium == true -> TitleMarkModel.Premium
            else -> null
        },
        emojiStatusId = (chat.emojiStatus?.type as? EmojiStatusTypeCustomEmoji)?.customEmojiId
            ?.takeIf { !savedMessages && !scamOrFake },
        botVerificationEmojiId = verification?.botVerificationIconCustomEmojiId?.takeIf { it != 0L },
        isSecret = chat.type is ChatTypeSecret,
        isDirectMessages = supergroup?.isDirectMessagesGroup == true,
        isMuted = muteFor > 0,
        isPinned = position?.isPinned == true,
        date = message?.date ?: chat.draftMessage?.date ?: 0,
        status = if (draft == null) message?.status(chat.lastReadOutboxMessageId, savedMessages) else null,
        unreadCount = chat.unreadCount,
        hasUnreadMention = chat.unreadMentionCount > 0,
        hasUnreadReaction = chat.unreadReactionCount > 0,
        hasUnreadPollVotes = chat.unreadPollVoteCount > 0,
        isMarkedAsUnread = chat.isMarkedAsUnread,
        author = if (draft == null && (preview as? ChatPreview.Message)?.hideAuthor != true) author() else null,
        preview = preview,
        typing = typing(),
        topics = if (draft == null) topForumTopics.map { it.toModel() } else [],
        tags = tags.map { TagModel(it.name.text.text, it.colorId) },
        hasOpenAppButton = (user?.type as? UserTypeBot)?.hasMainWebApp == true &&
            chat.unreadCount == 0 &&
            !chat.isMarkedAsUnread,
    )
}

private fun ChatListEntry.stories(): StoriesModel? {
    val active = stories?.takeIf { it.stories.isNotEmpty() }
    val unseen = active?.stories?.filter { it.storyId > active.maxReadStoryId }.orEmpty()
    return when {
        active != null && active.stories.any { it.isLive } -> StoriesModel.Live

        active != null -> StoriesModel.Stories(active.stories.size, unseen.size, unseen.any { it.isForCloseFriends })

        else -> when (user?.activeStoryState ?: supergroup?.activeStoryState) {
            is ActiveStoryStateLive -> StoriesModel.Live
            is ActiveStoryStateUnread -> StoriesModel.Stories(1, 1, false)
            is ActiveStoryStateRead -> StoriesModel.Stories(1, 0, false)
            else -> null
        }
    }
}

private fun ChatListEntry.avatarBadge(): AvatarBadgeModel? {
    val user = user
    val online = user != null &&
        user.type is UserTypeRegular &&
        !user.isSupport &&
        user.id != myUserId &&
        special != ServiceNotifications &&
        (user.status as? UserStatusOnline)?.expires?.let { it > Clock.System.now().epochSeconds } == true
    val videoChat = chat.type !is ChatTypePrivate && chat.type !is ChatTypeSecret &&
        chat.videoChat.groupCallId != 0 && chat.videoChat.hasParticipants
    val subscription = ((supergroup?.status as? ChatMemberStatusMember)?.memberUntilDate ?: 0) > 0
    return when {
        online -> AvatarBadgeModel.Online
        videoChat -> AvatarBadgeModel.VoiceChat
        chat.messageAutoDeleteTime > 0 -> AvatarBadgeModel.AutoDelete(chat.messageAutoDeleteTime)
        subscription -> AvatarBadgeModel.Subscription
        else -> null
    }
}

private fun ChatListEntry.author(): AuthorName? {
    val message = chat.lastMessage ?: return null
    val group = chat.type is ChatTypeBasicGroup || (chat.type as? ChatTypeSupergroup)?.isChannel == false
    return when {
        special == SavedMessages -> forwardAuthor()?.let(AuthorName::Name)
        !group || senderChat?.id == chat.id -> null
        message.isOutgoing -> AuthorName.You
        else -> (senderUser?.fullName() ?: senderChat?.title)?.let(AuthorName::Name)
    }
}

private fun ChatListEntry.forwardAuthor(): String? = when (val origin = chat.lastMessage?.forwardInfo?.origin) {
    is MessageOriginUser -> senderUser?.takeIf { it.id == origin.senderUserId }?.fullName()
    is MessageOriginHiddenUser -> origin.senderName
    is MessageOriginChat -> origin.authorSignature.ifEmpty { null }
    is MessageOriginChannel -> origin.authorSignature.ifEmpty { null }
    else -> null
}

private fun ChatListEntry.messagePreview(message: Message): ChatPreview.Message = message.toPreview(
    PreviewContext(
        sender = if (message.isOutgoing) MessageTextContext.You else StringResource.String(
            senderUser?.fullName() ?: senderChat?.title ?: chat.title,
        ),
        isChannel = (chat.type as? ChatTypeSupergroup)?.isChannel == true,
        isPrivate = chat.type is ChatTypePrivate || chat.type is ChatTypeSecret,
        showMedia = chat.type !is ChatTypeSecret,
        hidesCode = special == ServiceNotifications || special == VerificationCodes,
        users = mentionedUsers,
        myUserId = myUserId,
    ),
)

private fun ChatListEntry.secretChatPreview(): ChatPreview? {
    val secret = secretChat ?: return null
    val name = user?.firstName.orEmpty()
    val text = when (secret.state) {
        SecretChatStatePending -> StringResource.Text(Res.string.chatlist_secretchat_exkeys)

        SecretChatStateReady -> if (secret.isOutbound) {
            StringResource.Text(Res.string.chatlist_secretchat_joined, name)
        } else {
            StringResource.Text(Res.string.chatlist_secretchat_created, name)
        }

        SecretChatStateClosed -> StringResource.Text(Res.string.chatlist_secretchat_terminated)
    }
    return ChatPreview.Message(MessageDescription.Resource(text), hideAuthor = true)
}

private fun ChatListEntry.typing(): TypingModel? {
    val others = typing.filter { it.user?.id != myUserId && it.kind() != null }
    if (others.isEmpty()) return null
    return TypingModel(
        names = others.map { it.user?.firstName?.ifEmpty { null } ?: it.chat?.title.orEmpty() },
        kind = others.mapNotNull { it.kind() }.distinct().singleOrNull() ?: TypingKind.Text,
        inPrivateChat = others.size == 1 && (chat.type is ChatTypePrivate || chat.type is ChatTypeSecret),
    )
}
