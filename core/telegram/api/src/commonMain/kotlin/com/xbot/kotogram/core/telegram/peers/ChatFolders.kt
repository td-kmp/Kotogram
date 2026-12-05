package com.xbot.kotogram.core.telegram.peers

// Adapted from TelegramCore's ChatListFiltersState: TDLib's folders in their order, the main list among them.
data class ChatFolders(
    val entries: List<ChatFolderEntry>,
    val areTagsEnabled: Boolean,
)
