package com.xbot.kotogram.feature.chats.data.extensions

import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.feature.chats.domain.model.ChatError

internal fun TelegramError.toChatError(): ChatError = ChatError.Unknown(toString())
