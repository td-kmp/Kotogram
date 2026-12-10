package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Chat
import io.xbot.tdlib.api.ChatAvailableReactionsAll
import io.xbot.tdlib.api.ChatList
import io.xbot.tdlib.api.ChatNotificationSettings
import io.xbot.tdlib.api.ChatPermissions
import io.xbot.tdlib.api.ChatPosition
import io.xbot.tdlib.api.ChatSourceMtprotoProxy
import io.xbot.tdlib.api.ChatTypeSupergroup
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.ForumTopic
import io.xbot.tdlib.api.ForumTopicIcon
import io.xbot.tdlib.api.ForumTopicInfo
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.MessageSenderUser
import io.xbot.tdlib.api.MessageText
import io.xbot.tdlib.api.MessageTopicForum
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.VideoChat

internal fun AccountState.reduced(vararg updates: Update): AccountState =
    updates.fold(this, AccountClient.Store::reduce)

internal fun chat(
    id: Long,
    positions: List<ChatPosition> = [],
    lastMessage: Message? = null,
) = Chat(
    id = id,
    type = ChatTypeSupergroup(supergroupId = id),
    title = "Chat $id",
    permissions = ChatPermissions(),
    notificationSettings = ChatNotificationSettings(),
    availableReactions = ChatAvailableReactionsAll(),
    videoChat = VideoChat(),
    positions = positions,
    lastMessage = lastMessage,
)

internal fun position(
    list: ChatList,
    order: Long,
) = ChatPosition(list = list, order = order, source = ChatSourceMtprotoProxy)

internal fun message(
    id: Long,
    chatId: Long = FORUM,
    date: Int = 1_000,
    isOutgoing: Boolean = false,
    topicId: Int? = null,
    text: String = "text $id",
) = Message(
    id = id,
    chatId = chatId,
    senderId = MessageSenderUser(userId = 1),
    isOutgoing = isOutgoing,
    date = date,
    topicId = topicId?.let { MessageTopicForum(forumTopicId = it) },
    content = MessageText(text = FormattedText(text = text)),
)

internal fun topic(
    id: Int,
    lastMessage: Message? = null,
    order: Long = 0L,
    isPinned: Boolean = false,
    unreadCount: Int = 0,
    lastReadInboxMessageId: Long = 0L,
) = ForumTopic(
    info = ForumTopicInfo(
        chatId = FORUM,
        forumTopicId = id,
        name = "Topic $id",
        icon = ForumTopicIcon(color = 0, customEmojiId = 0L),
        creatorId = MessageSenderUser(userId = 1),
    ),
    lastMessage = lastMessage,
    order = order,
    isPinned = isPinned,
    unreadCount = unreadCount,
    lastReadInboxMessageId = lastReadInboxMessageId,
    notificationSettings = ChatNotificationSettings(),
)

internal const val FORUM = 7L
