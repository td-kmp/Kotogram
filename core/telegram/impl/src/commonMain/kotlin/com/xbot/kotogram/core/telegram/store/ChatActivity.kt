package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.ChatAction
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.MessageTopic

internal data class ChatActivity(
    val topicId: MessageTopic?,
    val senderId: MessageSender,
    val action: ChatAction,
)
