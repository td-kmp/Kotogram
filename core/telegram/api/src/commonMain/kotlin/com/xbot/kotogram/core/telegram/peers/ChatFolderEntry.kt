package com.xbot.kotogram.core.telegram.peers

import io.xbot.tdlib.api.ChatFolderInfo
import io.xbot.tdlib.api.ChatList
import io.xbot.tdlib.api.UpdateUnreadChatCount
import io.xbot.tdlib.api.UpdateUnreadMessageCount

data class ChatFolderEntry(
    val chatList: ChatList,
    val info: ChatFolderInfo?,
    val unreadChatCount: UpdateUnreadChatCount?,
    val unreadMessageCount: UpdateUnreadMessageCount?,
)
