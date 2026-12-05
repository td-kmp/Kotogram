package com.xbot.kotogram.feature.chats.impl.extensions

import com.xbot.kotogram.core.telegram.peers.ChatFolderEntry

internal val ChatFolderEntry.unreadCount: Int get() = unreadChatCount?.unreadCount ?: 0

internal val ChatFolderEntry.hasUnmutedUnread: Boolean get() = (unreadChatCount?.unreadUnmutedCount ?: 0) > 0
