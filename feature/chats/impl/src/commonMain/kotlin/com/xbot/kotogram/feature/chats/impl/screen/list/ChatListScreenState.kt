package com.xbot.kotogram.feature.chats.impl.screen.list

import com.xbot.kotogram.core.telegram.messages.ArchiveSummary
import com.xbot.kotogram.core.telegram.peers.ChatFolderEntry
import io.xbot.tdlib.api.ConnectionState
import io.xbot.tdlib.api.Sticker

internal data class ChatListScreenState(
    val tabs: List<ChatFolderEntry> = [],
    val archive: ArchiveSummary? = null,
    val customEmoji: Map<Long, Sticker> = emptyMap(),
    val connection: ConnectionState? = null,
    val stories: List<StoryPeerRow> = [],
)
