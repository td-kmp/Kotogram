package com.xbot.kotogram.core.telegram.messages

import io.xbot.tdlib.api.MessageTopic
import kotlinx.coroutines.flow.Flow

interface MessageHistoryRepository {
    fun messageHistory(
        chatId: Long,
        topicId: MessageTopic?,
        anchor: MessageHistoryAnchor,
        count: Int,
    ): Flow<MessageHistoryView>
}
