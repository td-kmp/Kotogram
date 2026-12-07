package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.ChatList
import io.xbot.tdlib.api.UpdateChatFolders
import io.xbot.tdlib.api.UpdateUnreadChatCount
import io.xbot.tdlib.api.UpdateUnreadMessageCount
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

internal data class ChatListsState(
    val orders: PersistentMap<ChatList, ChatListOrder> = persistentMapOf(),
    val folders: UpdateChatFolders? = null,
    val unreadChatCounts: PersistentMap<ChatList, UpdateUnreadChatCount> = persistentMapOf(),
    val unreadMessageCounts: PersistentMap<ChatList, UpdateUnreadMessageCount> = persistentMapOf(),
) : StoreState()
