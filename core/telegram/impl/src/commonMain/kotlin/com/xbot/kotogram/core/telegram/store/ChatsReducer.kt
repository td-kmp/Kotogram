package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.extensions.applying
import com.xbot.kotogram.core.telegram.extensions.changedMessageKey
import com.xbot.kotogram.core.telegram.extensions.isMessageChange
import com.xbot.kotogram.core.telegram.extensions.sender
import io.xbot.tdlib.api.Chat
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateChatAccentColors
import io.xbot.tdlib.api.UpdateChatActionBar
import io.xbot.tdlib.api.UpdateChatAddedToList
import io.xbot.tdlib.api.UpdateChatAvailableReactions
import io.xbot.tdlib.api.UpdateChatBackground
import io.xbot.tdlib.api.UpdateChatBlockList
import io.xbot.tdlib.api.UpdateChatBusinessBotManageBar
import io.xbot.tdlib.api.UpdateChatDefaultDisableNotification
import io.xbot.tdlib.api.UpdateChatDraftMessage
import io.xbot.tdlib.api.UpdateChatEmojiStatus
import io.xbot.tdlib.api.UpdateChatHasProtectedContent
import io.xbot.tdlib.api.UpdateChatHasScheduledMessages
import io.xbot.tdlib.api.UpdateChatHasWelcomeMessages
import io.xbot.tdlib.api.UpdateChatIsMarkedAsUnread
import io.xbot.tdlib.api.UpdateChatIsTranslatable
import io.xbot.tdlib.api.UpdateChatLastMessage
import io.xbot.tdlib.api.UpdateChatMessageAutoDeleteTime
import io.xbot.tdlib.api.UpdateChatMessageSender
import io.xbot.tdlib.api.UpdateChatNotificationSettings
import io.xbot.tdlib.api.UpdateChatPendingJoinRequests
import io.xbot.tdlib.api.UpdateChatPermissions
import io.xbot.tdlib.api.UpdateChatPhoto
import io.xbot.tdlib.api.UpdateChatPosition
import io.xbot.tdlib.api.UpdateChatReadInbox
import io.xbot.tdlib.api.UpdateChatReadOutbox
import io.xbot.tdlib.api.UpdateChatRemovedFromList
import io.xbot.tdlib.api.UpdateChatReplyMarkup
import io.xbot.tdlib.api.UpdateChatTextCompositionParameters
import io.xbot.tdlib.api.UpdateChatTheme
import io.xbot.tdlib.api.UpdateChatTitle
import io.xbot.tdlib.api.UpdateChatUnreadMentionCount
import io.xbot.tdlib.api.UpdateChatUnreadPollVoteCount
import io.xbot.tdlib.api.UpdateChatUnreadReactionCount
import io.xbot.tdlib.api.UpdateChatVideoChat
import io.xbot.tdlib.api.UpdateChatViewAsTopics
import io.xbot.tdlib.api.UpdateMessageContainsUnreadPollVotes
import io.xbot.tdlib.api.UpdateMessageMentionRead
import io.xbot.tdlib.api.UpdateMessageUnreadReactions
import io.xbot.tdlib.api.UpdateNewChat

// Adapted from TDLib's getting-started guide: every updateChat* goes into the app's copy of its chat.
internal fun AccountState.reduceChats(update: Update): AccountState {
    val reduced = peers.reduce(update)
    return if (reduced === peers) this else copy(peers = reduced)
}

@Suppress("LongMethod")
private fun PeersState.reduce(update: Update): PeersState = when (update) {
    is UpdateNewChat -> update.let { copy(chats = chats.putting(it.chat.id, it.chat)) }

    is UpdateChatTitle -> changingChat(update, UpdateChatTitle::chatId) { copy(title = it.title) }

    is UpdateChatPhoto -> changingChat(update, UpdateChatPhoto::chatId) { copy(photo = it.photo) }

    is UpdateChatAccentColors -> changingChat(update, UpdateChatAccentColors::chatId) {
        copy(
            accentColorId = it.accentColorId,
            backgroundCustomEmojiId = it.backgroundCustomEmojiId,
            upgradedGiftColors = it.upgradedGiftColors,
            profileAccentColorId = it.profileAccentColorId,
            profileBackgroundCustomEmojiId = it.profileBackgroundCustomEmojiId,
        )
    }

    is UpdateChatPermissions -> changingChat(update, UpdateChatPermissions::chatId) {
        copy(permissions = it.permissions)
    }

    is UpdateChatLastMessage -> changingChat(update, UpdateChatLastMessage::chatId) {
        copy(lastMessage = it.lastMessage, positions = it.positions)
    }

    is UpdateChatAddedToList -> changingChat(update, UpdateChatAddedToList::chatId) {
        copy(chatLists = chatLists.filter { list -> list != it.chatList } + it.chatList)
    }

    is UpdateChatRemovedFromList -> changingChat(update, UpdateChatRemovedFromList::chatId) {
        copy(
            chatLists = chatLists.filter { list ->
                list !=
                    it.chatList
            },
        )
    }

    is UpdateChatReadInbox -> changingChat(update, UpdateChatReadInbox::chatId) {
        copy(lastReadInboxMessageId = it.lastReadInboxMessageId, unreadCount = it.unreadCount)
    }

    is UpdateChatReadOutbox -> changingChat(update, UpdateChatReadOutbox::chatId) {
        copy(lastReadOutboxMessageId = it.lastReadOutboxMessageId)
    }

    is UpdateChatActionBar -> changingChat(update, UpdateChatActionBar::chatId) { copy(actionBar = it.actionBar) }

    is UpdateChatBusinessBotManageBar -> changingChat(update, UpdateChatBusinessBotManageBar::chatId) {
        copy(businessBotManageBar = it.businessBotManageBar)
    }

    is UpdateChatAvailableReactions -> changingChat(update, UpdateChatAvailableReactions::chatId) {
        copy(availableReactions = it.availableReactions)
    }

    is UpdateChatDraftMessage -> changingChat(update, UpdateChatDraftMessage::chatId) {
        copy(draftMessage = it.draftMessage, positions = it.positions)
    }

    is UpdateChatTextCompositionParameters -> changingChat(update, UpdateChatTextCompositionParameters::chatId) {
        copy(textCompositionParameters = it.textCompositionParameters)
    }

    is UpdateChatEmojiStatus -> changingChat(update, UpdateChatEmojiStatus::chatId) {
        copy(emojiStatus = it.emojiStatus)
    }

    is UpdateChatMessageSender -> changingChat(update, UpdateChatMessageSender::chatId) {
        copy(messageSenderId = it.messageSenderId)
    }

    is UpdateChatMessageAutoDeleteTime -> changingChat(update, UpdateChatMessageAutoDeleteTime::chatId) {
        copy(messageAutoDeleteTime = it.messageAutoDeleteTime)
    }

    is UpdateChatNotificationSettings -> changingChat(update, UpdateChatNotificationSettings::chatId) {
        copy(notificationSettings = it.notificationSettings)
    }

    is UpdateChatPendingJoinRequests -> changingChat(update, UpdateChatPendingJoinRequests::chatId) {
        copy(pendingJoinRequests = it.pendingJoinRequests)
    }

    is UpdateChatReplyMarkup -> changingChat(update, UpdateChatReplyMarkup::chatId) {
        copy(
            replyMarkupMessageId =
                it.replyMarkupMessage?.id ?: 0L,
        )
    }

    is UpdateChatBackground -> changingChat(update, UpdateChatBackground::chatId) { copy(background = it.background) }

    is UpdateChatTheme -> changingChat(update, UpdateChatTheme::chatId) { copy(theme = it.theme) }

    is UpdateChatUnreadMentionCount -> changingChat(update, UpdateChatUnreadMentionCount::chatId) {
        copy(unreadMentionCount = it.unreadMentionCount)
    }

    is UpdateChatUnreadReactionCount -> changingChat(update, UpdateChatUnreadReactionCount::chatId) {
        copy(unreadReactionCount = it.unreadReactionCount)
    }

    is UpdateChatUnreadPollVoteCount -> changingChat(update, UpdateChatUnreadPollVoteCount::chatId) {
        copy(unreadPollVoteCount = it.unreadPollVoteCount)
    }

    is UpdateChatVideoChat -> changingChat(update, UpdateChatVideoChat::chatId) { copy(videoChat = it.videoChat) }

    is UpdateChatDefaultDisableNotification -> changingChat(update, UpdateChatDefaultDisableNotification::chatId) {
        copy(defaultDisableNotification = it.defaultDisableNotification)
    }

    is UpdateChatHasProtectedContent -> changingChat(update, UpdateChatHasProtectedContent::chatId) {
        copy(hasProtectedContent = it.hasProtectedContent)
    }

    is UpdateChatIsTranslatable -> changingChat(update, UpdateChatIsTranslatable::chatId) {
        copy(isTranslatable = it.isTranslatable)
    }

    is UpdateChatIsMarkedAsUnread -> changingChat(update, UpdateChatIsMarkedAsUnread::chatId) {
        copy(isMarkedAsUnread = it.isMarkedAsUnread)
    }

    is UpdateChatViewAsTopics -> changingChat(update, UpdateChatViewAsTopics::chatId) {
        copy(viewAsTopics = it.viewAsTopics)
    }

    is UpdateChatBlockList -> chats[update.chatId].let { chat ->
        changingChat(update, UpdateChatBlockList::chatId) { copy(blockList = it.blockList) }
            .movingBlockedSender(chat?.sender(), was = chat?.blockList, now = update.blockList)
    }

    is UpdateChatHasScheduledMessages -> changingChat(update, UpdateChatHasScheduledMessages::chatId) {
        copy(hasScheduledMessages = it.hasScheduledMessages)
    }

    is UpdateChatHasWelcomeMessages -> changingChat(update, UpdateChatHasWelcomeMessages::chatId) {
        copy(hasWelcomeMessages = it.hasWelcomeMessages)
    }

    is UpdateChatPosition -> changingChat(update, UpdateChatPosition::chatId) { update ->
        val others = positions.filter { it.list != update.position.list }
        copy(positions = if (update.position.order == 0L) others else others + update.position)
    }

    is UpdateMessageMentionRead -> changingChat(update, UpdateMessageMentionRead::chatId) {
        copy(unreadMentionCount = it.unreadMentionCount)
    }.applyingToLastMessage(update)

    is UpdateMessageUnreadReactions -> changingChat(update, UpdateMessageUnreadReactions::chatId) {
        copy(unreadReactionCount = it.unreadReactionCount)
    }.applyingToLastMessage(update)

    is UpdateMessageContainsUnreadPollVotes -> changingChat(update, UpdateMessageContainsUnreadPollVotes::chatId) {
        copy(unreadPollVoteCount = it.unreadPollVoteCount)
    }.applyingToLastMessage(update)

    else if update.isMessageChange -> update.let { applyingToLastMessage(it) }

    else -> this
}

// Adapted from Redux Toolkit's entity adapter, updateOne: an update of one chat, found by its id.
private inline fun <A> PeersState.changingChat(
    update: A,
    chatId: (A) -> Long,
    change: Chat.(A) -> Chat,
): PeersState = changing(chatId(update)) { it.change(update) }

private fun PeersState.applyingToLastMessage(update: Update): PeersState {
    val key = update.changedMessageKey() ?: return this
    return changing(key.chatId) { chat ->
        val last = chat.lastMessage
        if (last?.id == key.messageId) chat.copy(lastMessage = last.applying(update)) else chat
    }
}

private inline fun PeersState.changing(
    chatId: Long,
    change: (Chat) -> Chat,
): PeersState {
    val chat = chats[chatId] ?: return this
    val changed = change(chat)
    return if (changed === chat) this else copy(chats = chats.putting(chatId, changed))
}
