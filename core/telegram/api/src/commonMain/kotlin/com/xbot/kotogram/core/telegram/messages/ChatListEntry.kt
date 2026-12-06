package com.xbot.kotogram.core.telegram.messages

import io.xbot.tdlib.api.Chat
import io.xbot.tdlib.api.ChatActiveStories
import io.xbot.tdlib.api.ChatFolderInfo
import io.xbot.tdlib.api.ChatPosition
import io.xbot.tdlib.api.ForumTopic
import io.xbot.tdlib.api.ScopeNotificationSettings
import io.xbot.tdlib.api.SecretChat
import io.xbot.tdlib.api.Supergroup
import io.xbot.tdlib.api.User

// Adapted from TelegramCore's EngineChatList.Item: a chat's row, or a forum topic's row when topic is set.
class ChatListEntry(
    val chat: Chat,
    val topic: ForumTopic? = null,
    val position: ChatPosition? = null,
    val senderUser: User? = null,
    val senderChat: Chat? = null,
    val user: User? = null,
    val supergroup: Supergroup? = null,
    val secretChat: SecretChat? = null,
    val typing: List<ChatTyping> = [],
    val stories: ChatActiveStories? = null,
    val scopeSettings: ScopeNotificationSettings? = null,
    val topForumTopics: List<ForumTopicEntry> = [],
    val tags: List<ChatFolderInfo> = [],
    val mentionedUsers: List<User> = [],
    val special: SpecialChat? = null,
    val myUserId: Long = 0L,
)
