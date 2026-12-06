package com.xbot.kotogram.core.telegram.extensions

import io.xbot.tdlib.api.FoundMessages
import io.xbot.tdlib.api.Message

internal fun FoundMessages.appending(next: FoundMessages): FoundMessages {
    val known = messages.mapTo(HashSet()) { it.chatId to it.id }
    return next.copy(messages = messages + next.messages.filter { (it.chatId to it.id) !in known })
}

internal fun FoundMessages.adding(message: Message): FoundMessages =
    if (messages.any { it.chatId == message.chatId && it.id == message.id }) {
        this
    } else {
        copy(messages = [message] + messages, totalCount = totalCount + 1)
    }

internal fun FoundMessages.removing(
    chatId: Long,
    messageIds: List<Long>,
): FoundMessages {
    val kept = messages.filterNot { it.chatId == chatId && it.id in messageIds }
    return if (kept.size == messages.size) {
        this
    } else {
        copy(messages = kept, totalCount = maxOf(0, totalCount - (messages.size - kept.size)))
    }
}
