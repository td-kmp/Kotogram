package com.xbot.kotogram.core.telegram.messages

import io.xbot.tdlib.api.Chat
import io.xbot.tdlib.api.UpdateUnreadChatCount
import io.xbot.tdlib.api.UpdateUnreadMessageCount

// Adapted from TelegramCore's EngineChatList.GroupItem: the archive's row, with TDLib's counts once it has them.
class ArchiveSummary(
    val chats: List<Chat>,
    val unreadChatCount: UpdateUnreadChatCount?,
    val unreadMessageCount: UpdateUnreadMessageCount?,
)
