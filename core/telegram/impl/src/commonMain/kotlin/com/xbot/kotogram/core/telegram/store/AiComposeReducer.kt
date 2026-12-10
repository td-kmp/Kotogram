package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateDeleteMessages
import io.xbot.tdlib.api.UpdateMessageContent
import io.xbot.tdlib.api.UpdateTextCompositionStyles

// Adapted from TelegramCore's SummarizationMessageAttribute: a summary lives with its message's content.
internal fun AccountState.reduceAiCompose(update: Update): AccountState {
    val reduced = aiCompose.reduce(update)
    return if (reduced === aiCompose) this else copy(aiCompose = reduced)
}

private fun AiComposeState.reduce(update: Update): AiComposeState = when (update) {
    is UpdateTextCompositionStyles -> update.let { copy(textCompositionStyles = it.styles) }
    is UpdateDeleteMessages -> update.let { if (it.isPermanent) without(it.chatId, it.messageIds) else this }
    is UpdateMessageContent -> update.let { without(it.chatId, [it.messageId]) }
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

internal fun AiComposeState.withMessageSummary(
    key: MessageSummaryKey,
    summary: FormattedText,
): AiComposeState = copy(summaries = summaries.putting(key, summary))
