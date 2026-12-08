package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateDeleteMessages
import io.xbot.tdlib.api.UpdateMessageContent
import io.xbot.tdlib.api.UpdateTextCompositionStyles

// Adapted from TelegramCore's SummarizationMessageAttribute: a summary lives with its message's content.
internal fun AccountState.reduceAiCompose(action: Any): AccountState {
    val reduced = aiCompose.reduce(action)
    return if (reduced === aiCompose) this else copy(aiCompose = reduced)
}

private fun AiComposeState.reduce(action: Any): AiComposeState = when (action) {
    is MessageSummaryLoaded -> action.let { copy(summaries = summaries.putting(it.key, it.summary)) }
    is UpdateTextCompositionStyles -> action.let { copy(textCompositionStyles = it.styles) }
    is UpdateDeleteMessages -> action.let { if (it.isPermanent) without(it.chatId, it.messageIds) else this }
    is UpdateMessageContent -> action.let { without(it.chatId, [it.messageId]) }
    else -> this
}

private fun AiComposeState.without(
    chatId: Long,
    messageIds: List<Long>,
): AiComposeState {
    if (summaries.isEmpty()) return this
    val left = summaries.keys.filter { it.chatId == chatId && it.messageId in messageIds }
    return if (left.isEmpty()) this else copy(summaries = left.fold(summaries) { all, key -> all.removing(key) })
}
