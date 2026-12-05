package com.xbot.kotogram.core.telegram.messages

import io.xbot.tdlib.api.Chat
import io.xbot.tdlib.api.ChatAction
import io.xbot.tdlib.api.User

class ChatTyping(
    val user: User?,
    val chat: Chat?,
    val action: ChatAction,
)
