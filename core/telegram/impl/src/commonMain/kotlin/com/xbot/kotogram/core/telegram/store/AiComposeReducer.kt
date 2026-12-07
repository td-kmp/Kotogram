package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateDeleteMessages
import io.xbot.tdlib.api.UpdateMessageContent
import io.xbot.tdlib.api.UpdateTextCompositionStyles

// Adapted from TelegramCore's SummarizationMessageAttribute: a summary lives with its message's content.
internal val AiComposeReducer = reducer(AccountState::aiCompose, { copy(aiCompose = it) }) {
    on<MessageSummaryLoaded> { copy(summaries = summaries.putting(it.key, it.summary)) }

    on<UpdateTextCompositionStyles> { copy(textCompositionStyles = it.styles) }

    on<UpdateDeleteMessages> { if (it.isPermanent) without(it.chatId, it.messageIds) else this }

    on<UpdateMessageContent> { without(it.chatId, [it.messageId]) }
}

private fun AiComposeState.without(
    chatId: Long,
    messageIds: List<Long>,
): AiComposeState {
    if (summaries.isEmpty()) return this
    val left = summaries.keys.filter { it.chatId == chatId && it.messageId in messageIds }
    return if (left.isEmpty()) this else copy(summaries = left.fold(summaries) { all, key -> all.removing(key) })
}
