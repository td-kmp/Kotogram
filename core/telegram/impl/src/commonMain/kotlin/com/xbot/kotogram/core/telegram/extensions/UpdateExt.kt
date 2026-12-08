package com.xbot.kotogram.core.telegram.extensions

import com.xbot.kotogram.core.telegram.store.MessageKey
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

internal fun Update.changedMessageKey(): MessageKey? = when (this) {
    is UpdateMessageSendSucceeded -> MessageKey(message.chatId, oldMessageId)
    is UpdateMessageSendFailed -> MessageKey(message.chatId, oldMessageId)
    is UpdateMessageContent -> MessageKey(chatId, messageId)
    is UpdateMessageEphemeralContent -> MessageKey(chatId, messageId)
    is UpdateMessageEdited -> MessageKey(chatId, messageId)
    is UpdateMessageInteractionInfo -> MessageKey(chatId, messageId)
    is UpdateMessageIsPinned -> MessageKey(chatId, messageId)
    is UpdateMessageContentOpened -> MessageKey(chatId, messageId)
    is UpdateMessageMentionRead -> MessageKey(chatId, messageId)
    is UpdateMessageUnreadReactions -> MessageKey(chatId, messageId)
    is UpdateMessageContainsUnreadPollVotes -> MessageKey(chatId, messageId)
    is UpdateMessageFactCheck -> MessageKey(chatId, messageId)
    is UpdateMessageSuggestedPostInfo -> MessageKey(chatId, messageId)
    else -> null
}

internal val MESSAGE_CHANGES = [
    UpdateMessageSendSucceeded::class,
    UpdateMessageSendFailed::class,
    UpdateMessageContent::class,
    UpdateMessageEphemeralContent::class,
    UpdateMessageEdited::class,
    UpdateMessageInteractionInfo::class,
    UpdateMessageIsPinned::class,
    UpdateMessageContentOpened::class,
    UpdateMessageMentionRead::class,
    UpdateMessageUnreadReactions::class,
    UpdateMessageContainsUnreadPollVotes::class,
    UpdateMessageFactCheck::class,
    UpdateMessageSuggestedPostInfo::class,
]

internal val Update.isMessageChange: Boolean
    get() = this::class in MESSAGE_CHANGES
