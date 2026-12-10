package com.xbot.kotogram.core.telegram.extensions

import com.xbot.kotogram.core.telegram.peers.ChatFolderEntry

val ChatFolderEntry.unreadCount: Int get() = unreadChatCount?.unreadCount ?: 0

val ChatFolderEntry.hasUnmutedUnread: Boolean get() = (unreadChatCount?.unreadUnmutedCount ?: 0) > 0
