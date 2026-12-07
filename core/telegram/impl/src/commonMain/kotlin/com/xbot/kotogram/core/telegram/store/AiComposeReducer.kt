package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateDeleteMessages
import io.xbot.tdlib.api.UpdateMessageContent
import io.xbot.tdlib.api.UpdateTextCompositionStyles

// Adapted from TelegramCore's SummarizationMessageAttribute: a summary lives with its message's content.
internal object AiComposeReducer : SliceReducer<AiComposeState>(
    AccountState::aiCompose,
    { state, aiCompose -> state.copy(aiCompose = aiCompose) },
) {
    override fun reduce(
        slice: AiComposeState,
        update: Update,
    ): AiComposeState = when (update) {
        is UpdateTextCompositionStyles -> slice.copy(textCompositionStyles = update.styles)
        is UpdateDeleteMessages -> if (update.isPermanent) slice.without(update.chatId, update.messageIds) else slice
        is UpdateMessageContent -> slice.without(update.chatId, [update.messageId])
        else -> slice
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
