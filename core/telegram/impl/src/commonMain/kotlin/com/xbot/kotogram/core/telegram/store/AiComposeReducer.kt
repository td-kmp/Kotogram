package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateDeleteMessages
import io.xbot.tdlib.api.UpdateMessageContent
import io.xbot.tdlib.api.UpdateTextCompositionStyles

// Adapted from TelegramCore's SummarizationMessageAttribute: a summary lives with its message's content.
internal object AiComposeReducer {
    fun reduce(
        state: AccountState,
        update: Update,
    ): AccountState {
        val ai = state.aiCompose
        val reduced = when (update) {
            is UpdateTextCompositionStyles -> ai.copy(textCompositionStyles = update.styles)
            is UpdateDeleteMessages -> if (update.isPermanent) ai.without(update.chatId, update.messageIds) else ai
            is UpdateMessageContent -> ai.without(update.chatId, [update.messageId])
            else -> return state
        }
        return if (reduced === ai) state else state.copy(aiCompose = reduced)
    }

    private fun AiComposeState.without(
        chatId: Long,
        messageIds: List<Long>,
    ): AiComposeState {
        if (summaries.isEmpty()) return this
        val left = summaries.keys.filter { it.chatId == chatId && it.messageId in messageIds }
        return if (left.isEmpty()) this else copy(summaries = left.fold(summaries) { all, key -> all.removing(key) })
    }
}
