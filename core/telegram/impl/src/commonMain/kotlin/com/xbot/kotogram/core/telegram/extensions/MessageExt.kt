package com.xbot.kotogram.core.telegram.extensions

import io.xbot.tdlib.api.CallDiscardReasonDeclined
import io.xbot.tdlib.api.CallDiscardReasonMissed
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.MessageCall
import io.xbot.tdlib.api.MessageGroupCall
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

internal fun Message.isCall(): Boolean = content is MessageCall || content is MessageGroupCall

// Copied from TDLib's get_message_content_index_mask: a missed call is incoming and missed or declined.
internal fun Message.isMissedCall(): Boolean = !isOutgoing && when (val content = content) {
    is MessageCall -> content.discardReason.let { it is CallDiscardReasonMissed || it is CallDiscardReasonDeclined }
    is MessageGroupCall -> content.wasMissed
    else -> false
}
