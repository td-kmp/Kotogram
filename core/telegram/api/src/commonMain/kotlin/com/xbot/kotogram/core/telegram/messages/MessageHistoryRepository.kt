package com.xbot.kotogram.core.telegram.messages

import io.xbot.tdlib.api.MessageTopic

interface MessageHistoryRepository {
    fun messageHistoryContext(
        chatId: Long,
        topicId: MessageTopic?,
        anchor: MessageHistoryAnchor,
        count: Int,
    ): MessageHistoryContext

    // Adapted from TelegramCore's installInteractiveReadMessagesAction: installed while a screen shows the history's end.
    suspend fun installInteractiveReadMessagesAction(
        chatId: Long,
        topicId: MessageTopic?,
    ): Nothing
}
