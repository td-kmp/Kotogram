package com.xbot.kotogram.feature.chats.impl.screen.list

import io.xbot.tdlib.api.Sticker

internal data class ChatListPageState(
    val rows: List<ChatListRow> = [],
    val customEmoji: Map<Long, Sticker> = emptyMap(),
    val isLoading: Boolean = false,
    val isComplete: Boolean = false,
    val loadFailed: Boolean = false,
)
