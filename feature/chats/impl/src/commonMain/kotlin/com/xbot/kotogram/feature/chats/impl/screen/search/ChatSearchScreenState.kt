package com.xbot.kotogram.feature.chats.impl.screen.search

import com.xbot.kotogram.feature.chats.impl.screen.list.ChatListRow
import io.xbot.tdlib.api.Sticker

internal data class ChatSearchScreenState(
    val rows: List<ChatListRow> = [],
    val isRecent: Boolean = true,
    val customEmoji: Map<Long, Sticker> = emptyMap(),
)
