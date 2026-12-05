package com.xbot.kotogram.feature.chats.impl.extensions

import com.xbot.kotogram.core.telegram.messages.ArchiveSummary

internal val ArchiveSummary.unreadCount: Int get() = unreadChatCount?.unreadCount ?: 0

internal val ArchiveSummary.hasUnmutedUnread: Boolean get() = (unreadChatCount?.unreadUnmutedCount ?: 0) > 0
