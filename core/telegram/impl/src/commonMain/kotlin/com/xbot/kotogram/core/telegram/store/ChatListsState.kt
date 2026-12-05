package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.ChatList
import io.xbot.tdlib.api.UpdateChatFolders
import io.xbot.tdlib.api.UpdateUnreadChatCount
import io.xbot.tdlib.api.UpdateUnreadMessageCount
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

internal class ChatListsState(
    val orders: PersistentMap<ChatList, ChatListOrder> = persistentMapOf(),
    val folders: UpdateChatFolders? = null,
    val unreadChatCounts: PersistentMap<ChatList, UpdateUnreadChatCount> = persistentMapOf(),
    val unreadMessageCounts: PersistentMap<ChatList, UpdateUnreadMessageCount> = persistentMapOf(),
) {
    fun copy(
        orders: PersistentMap<ChatList, ChatListOrder> = this.orders,
        folders: UpdateChatFolders? = this.folders,
        unreadChatCounts: PersistentMap<ChatList, UpdateUnreadChatCount> = this.unreadChatCounts,
        unreadMessageCounts: PersistentMap<ChatList, UpdateUnreadMessageCount> = this.unreadMessageCounts,
    ) = ChatListsState(orders, folders, unreadChatCounts, unreadMessageCounts)
}
