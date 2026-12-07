package com.xbot.kotogram.core.telegram.extensions

import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateMessageContainsUnreadPollVotes
import io.xbot.tdlib.api.UpdateMessageContent
import io.xbot.tdlib.api.UpdateMessageContentOpened
import io.xbot.tdlib.api.UpdateMessageEdited
import io.xbot.tdlib.api.UpdateMessageEphemeralContent
import io.xbot.tdlib.api.UpdateMessageFactCheck
import io.xbot.tdlib.api.UpdateMessageInteractionInfo
import io.xbot.tdlib.api.UpdateMessageIsPinned
import io.xbot.tdlib.api.UpdateMessageMentionRead
import io.xbot.tdlib.api.UpdateMessageSendFailed
import io.xbot.tdlib.api.UpdateMessageSendSucceeded
import io.xbot.tdlib.api.UpdateMessageSuggestedPostInfo
import io.xbot.tdlib.api.UpdateMessageUnreadReactions

internal fun Message.applying(update: Update): Message {
    val key = update.changedMessageKey()
    if (key == null || key.chatId != chatId || key.messageId != id) return this
    return patched(update)
}

private fun Message.patched(update: Update): Message = when (update) {
    is UpdateMessageSendSucceeded -> update.message
    is UpdateMessageSendFailed -> update.message
    is UpdateMessageContent -> copy(content = update.newContent)
    is UpdateMessageEphemeralContent -> copy(ephemeralContent = update.ephemeralContent)
    is UpdateMessageEdited -> copy(editDate = update.editDate, replyMarkup = update.replyMarkup)
    is UpdateMessageInteractionInfo -> copy(interactionInfo = update.interactionInfo)
    is UpdateMessageIsPinned -> copy(isPinned = update.isPinned)
    is UpdateMessageContentOpened -> copy(content = content.opened())
    is UpdateMessageMentionRead -> copy(containsUnreadMention = false)
    is UpdateMessageUnreadReactions -> copy(unreadReactions = update.unreadReactions)
    is UpdateMessageContainsUnreadPollVotes -> copy(containsUnreadPollVotes = update.containsUnreadPollVotes)
    is UpdateMessageFactCheck -> copy(factCheck = update.factCheck)
    is UpdateMessageSuggestedPostInfo -> copy(suggestedPostInfo = update.suggestedPostInfo)
    else -> this
}

// Copied from TDLib's DialogDate::get_dialog_order: the date, then the last server message id before this one.
internal fun Message.order(): Long = (date.toLong() shl Int.SIZE_BITS) + (id shr SERVER_MESSAGE_ID_SHIFT)

private const val SERVER_MESSAGE_ID_SHIFT = 20
