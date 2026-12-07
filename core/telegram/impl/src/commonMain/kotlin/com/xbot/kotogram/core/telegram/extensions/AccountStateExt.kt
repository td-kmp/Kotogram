@file:Suppress("TooManyFunctions")

package com.xbot.kotogram.core.telegram.extensions

import com.xbot.kotogram.core.telegram.messages.ArchiveSummary
import com.xbot.kotogram.core.telegram.messages.ChatListEntry
import com.xbot.kotogram.core.telegram.messages.ChatTyping
import com.xbot.kotogram.core.telegram.messages.ForumTopicEntry
import com.xbot.kotogram.core.telegram.messages.SpecialChat
import com.xbot.kotogram.core.telegram.peers.ChatFolderEntry
import com.xbot.kotogram.core.telegram.peers.ChatFolders
import com.xbot.kotogram.core.telegram.store.AccountState
import com.xbot.kotogram.core.telegram.store.ForumTopicKey
import io.xbot.tdlib.api.Chat
import io.xbot.tdlib.api.ChatFolderInfo
import io.xbot.tdlib.api.ChatList
import io.xbot.tdlib.api.ChatListArchive
import io.xbot.tdlib.api.ChatListFolder
import io.xbot.tdlib.api.ChatListMain
import io.xbot.tdlib.api.ChatTypePrivate
import io.xbot.tdlib.api.ChatTypeSecret
import io.xbot.tdlib.api.ChatTypeSupergroup
import io.xbot.tdlib.api.ForumTopic
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.MessageSenderChat
import io.xbot.tdlib.api.MessageSenderUser
import io.xbot.tdlib.api.MessageTopic
import io.xbot.tdlib.api.MessageTopicForum
import io.xbot.tdlib.api.Supergroup
import io.xbot.tdlib.api.User

internal fun AccountState.chatListEntries(
    list: ChatList,
    count: Int,
): List<ChatListEntry> = chatLists.orders[list]?.chatIds.orEmpty().asSequence()
    .mapNotNull { id -> peers.chats[id]?.let { chatListEntry(it, list) } }
    .take(count)
    .toList()

internal fun AccountState.chatListEntries(chatIds: List<Long>): List<ChatListEntry> =
    chatIds.mapNotNull { id -> peers.chats[id]?.let { chatListEntry(it, list = null) } }

internal fun AccountState.forumTopicEntries(chatId: Long): List<ChatListEntry> {
    val chat = peers.chats[chatId]
    val list = forumTopics[chatId]
    if (chat == null || list == null) return []
    return list.topicIds.mapNotNull { id -> list.topics[id]?.let { forumTopicEntry(chat, it) } }
}

internal fun AccountState.archiveSummary(): ArchiveSummary? {
    val chatIds = chatLists.orders[ChatListArchive]?.chatIds.orEmpty()
    if (chatIds.isEmpty()) return null
    return ArchiveSummary(
        chats = chatIds.take(ARCHIVE_PREVIEW_CHATS).mapNotNull { peers.chats[it] },
        unreadChatCount = chatLists.unreadChatCounts[ChatListArchive],
        unreadMessageCount = chatLists.unreadMessageCounts[ChatListArchive],
    )
}

internal fun AccountState.chatFolders(): ChatFolders? {
    val update = chatLists.folders ?: return null
    val entries = update.chatFolders.map { folderEntry(ChatListFolder(chatFolderId = it.id), it) }.toMutableList()
    entries.add(update.mainChatListPosition.coerceIn(0, entries.size), folderEntry(ChatListMain, info = null))
    return ChatFolders(entries = entries, areTagsEnabled = update.areTagsEnabled)
}

internal fun AccountState.hasSameRowsAs(other: AccountState): Boolean = peers === other.peers &&
    chatActivities === other.chatActivities &&
    activeStories === other.activeStories &&
    scopeNotificationSettings === other.scopeNotificationSettings &&
    forumTopics === other.forumTopics &&
    chatLists.folders === other.chatLists.folders &&
    options == other.options

internal fun AccountState.uncountedChatLists(): Set<ChatList> {
    val folders = chatLists.folders?.chatFolders.orEmpty().map { ChatListFolder(chatFolderId = it.id) }
    val counted = chatLists.unreadChatCounts
    return (listOf(ChatListMain, ChatListArchive) + folders).filterTo(LinkedHashSet()) { it !in counted }
}

internal fun AccountState.staleForumTopics(): Set<ForumTopicKey> = forumTopics.flatMapTo(LinkedHashSet()) { entry ->
    entry.value.staleTopicIds.map { ForumTopicKey(chatId = entry.key, forumTopicId = it) }
}

internal fun AccountState.chatListEntry(
    chat: Chat,
    list: ChatList?,
): ChatListEntry {
    val supergroup = supergroupOf(chat)
    val last = chat.lastMessage
    return ChatListEntry(
        chat = chat,
        position = list?.let { chat.positions.firstOrNull { position -> position.list == it } },
        senderUser = last?.senderId?.let(::userOf),
        senderChat = last?.senderId?.let(::chatOf),
        user = userIdOf(chat)?.let { peers.users[it] },
        supergroup = supergroup,
        secretChat = (chat.type as? ChatTypeSecret)?.let { peers.secretChats[it.secretChatId] },
        typing = typingIn(chat.id, topicId = null),
        stories = activeStories[chat.id],
        scopeSettings = scopeNotificationSettings[chat.notificationSettingsScope()],
        topForumTopics = if (supergroup?.isForum == true) topForumTopicsOf(chat.id) else [],
        tags = tagsOf(chat),
        mentionedUsers = mentionedUsersIn(last),
        special = specialChatOf(chat),
        myUserId = options.myUserId,
    )
}

private fun AccountState.forumTopicEntry(
    chat: Chat,
    topic: ForumTopic,
): ChatListEntry {
    val last = topic.lastMessage
    return ChatListEntry(
        chat = chat,
        topic = topic,
        senderUser = last?.senderId?.let(::userOf),
        senderChat = last?.senderId?.let(::chatOf),
        supergroup = supergroupOf(chat),
        typing = typingIn(chat.id, MessageTopicForum(forumTopicId = topic.info.forumTopicId)),
        scopeSettings = scopeNotificationSettings[chat.notificationSettingsScope()],
        mentionedUsers = mentionedUsersIn(last),
        myUserId = options.myUserId,
    )
}

private fun AccountState.folderEntry(
    list: ChatList,
    info: ChatFolderInfo?,
) = ChatFolderEntry(
    chatList = list,
    info = info,
    unreadChatCount = chatLists.unreadChatCounts[list],
    unreadMessageCount = chatLists.unreadMessageCounts[list],
)

private fun AccountState.userOf(sender: MessageSender): User? = (sender as? MessageSenderUser)?.let {
    peers.users[it.userId]
}

private fun AccountState.chatOf(sender: MessageSender): Chat? = (sender as? MessageSenderChat)?.let {
    peers.chats[it.chatId]
}

private fun AccountState.supergroupOf(chat: Chat): Supergroup? =
    (chat.type as? ChatTypeSupergroup)?.let { peers.supergroups[it.supergroupId] }

private fun userIdOf(chat: Chat): Long? = when (val type = chat.type) {
    is ChatTypePrivate -> type.userId
    is ChatTypeSecret -> type.userId
    else -> null
}

private fun AccountState.typingIn(
    chatId: Long,
    topicId: MessageTopic?,
): List<ChatTyping> = chatActivities[chatId].orEmpty()
    .filter { topicId == null || it.topicId == topicId }
    .map { ChatTyping(user = userOf(it.senderId), chat = chatOf(it.senderId), action = it.action) }

private fun AccountState.topForumTopicsOf(chatId: Long): List<ForumTopicEntry> {
    val list = forumTopics[chatId] ?: return []
    return list.topicIds.asSequence()
        .mapNotNull { list.topics[it] }
        .filterNot { it.info.isHidden }
        .take(FORUM_PREVIEW_TOPICS)
        .map { ForumTopicEntry(info = it.info, isUnread = it.isUnread()) }
        .toList()
}

private fun AccountState.tagsOf(chat: Chat): List<ChatFolderInfo> {
    val update = chatLists.folders?.takeIf { it.areTagsEnabled } ?: return []
    return update.chatFolders.filter { folder ->
        folder.colorId >= 0 && chat.chatLists.any { it is ChatListFolder && it.chatFolderId == folder.id }
    }
}

private fun AccountState.mentionedUsersIn(message: Message?): List<User> =
    message?.content?.mentionedUserIds().orEmpty().mapNotNull { peers.users[it] }

private fun AccountState.specialChatOf(chat: Chat): SpecialChat? = when (chat.id) {
    0L -> null
    options.myUserId -> SpecialChat.SavedMessages
    options.repliesBotChatId -> SpecialChat.Replies
    options.serviceNotificationsChatId -> SpecialChat.ServiceNotifications
    options.verificationCodesBotChatId -> SpecialChat.VerificationCodes
    else -> null
}

private const val ARCHIVE_PREVIEW_CHATS = 20
private const val FORUM_PREVIEW_TOPICS = 5
