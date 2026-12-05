package com.xbot.kotogram.core.telegram.messages

import io.xbot.tdlib.api.ForumTopicInfo

// Adapted from TelegramCore's EngineChatList.ForumTopicData: a topic named in its forum's row.
class ForumTopicEntry(
    val info: ForumTopicInfo,
    val isUnread: Boolean,
)
