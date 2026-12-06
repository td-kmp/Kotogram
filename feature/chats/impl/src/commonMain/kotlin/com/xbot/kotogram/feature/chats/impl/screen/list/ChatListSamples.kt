package com.xbot.kotogram.feature.chats.impl.screen.list

import com.xbot.kotogram.core.designsystem.component.MessageStatus
import com.xbot.kotogram.core.resources.MessageDescription
import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.StringResource
import com.xbot.kotogram.core.resources.chat_list_photo1
import com.xbot.kotogram.feature.chats.impl.extensions.firstGrapheme
import io.xbot.tdlib.api.FormattedText
import kotlin.time.Clock

internal val SampleRows = [
    sampleRow(1, "Anastasia", "And you?", date = minutesAgo(10), unread = 5, color = 0),
    sampleRow(
        2,
        "I want to be with you",
        "Hi, it's Nastya. I'm about to turn thirty, I have a husband and a son…",
        date = minutesAgo(3 * DAY_MINUTES),
        muted = true,
        pinned = true,
        color = 2,
    ),
    sampleRow(
        3,
        "Nastya",
        "goodnight",
        date = minutesAgo(30 * DAY_MINUTES),
        pinned = true,
        color = 3,
        status = MessageStatus.Read,
    ),
    sampleRow(
        4,
        "Emergency | News 18+",
        "A ten-year-old boy crashed his quad bike",
        date = minutesAgo(120),
        unread = 537,
        muted = true,
        color = 0,
        photo = true,
    ),
    sampleRow(
        5,
        "Live • News",
        "",
        date = minutesAgo(121),
        unread = 37,
        muted = true,
        color = 3,
        photo = true,
    ),
    sampleRow(
        6,
        "Rozetked Discuss",
        "Sure, and some more memory for it…",
        date = minutesAgo(123),
        unread = 189_700,
        muted = true,
        color = 1,
        sender = "King Crimson",
    ),
    sampleRow(
        7,
        "Proxy MTProto",
        "Server: Unknown Port: 443 Secret: ee…",
        date = minutesAgo(125),
        unread = 6_300,
        muted = true,
        color = 5,
    ),
]

@Suppress("LongParameterList")
internal fun sampleRow(
    id: Long,
    title: String,
    text: String,
    date: Int,
    color: Int,
    unread: Int = 0,
    muted: Boolean = false,
    pinned: Boolean = false,
    status: MessageStatus? = null,
    photo: Boolean = false,
    sender: String? = null,
) = ChatListRow(
    chatId = id,
    title = RowTitle.Name(title),
    avatar = AvatarModel(photo = null, thumbnail = null, letters = title.firstGrapheme(), colorIndex = color),
    stories = null,
    avatarBadge = null,
    mark = null,
    emojiStatusId = null,
    botVerificationEmojiId = null,
    isSecret = false,
    isDirectMessages = false,
    isMuted = muted,
    isPinned = pinned,
    date = date,
    status = status,
    unreadCount = unread,
    hasUnreadMention = false,
    hasUnreadReaction = false,
    hasUnreadPollVotes = false,
    isMarkedAsUnread = false,
    author = sender?.let(AuthorName::Name),
    preview = ChatPreview.Message(
        content = if (photo && text.isEmpty()) {
            MessageDescription.Resource(StringResource.Plural(Res.plurals.chat_list_photo1, 1, 1))
        } else {
            MessageDescription.Formatted(FormattedText(text = text))
        },
        icon = null,
        thumbnails = [],
        hideAuthor = false,
    ),
    typing = null,
    topics = [],
    tags = [],
    hasOpenAppButton = false,
)

internal fun minutesAgo(minutes: Int): Int = (Clock.System.now().epochSeconds - minutes * MINUTE_SECONDS).toInt()

private const val MINUTE_SECONDS = 60L
private const val DAY_MINUTES = 24 * 60
