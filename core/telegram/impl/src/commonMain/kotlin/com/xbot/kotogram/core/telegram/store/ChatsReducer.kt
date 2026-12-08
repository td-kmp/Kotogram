package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.extensions.applying
import com.xbot.kotogram.core.telegram.extensions.changedMessageKey
import com.xbot.kotogram.core.telegram.extensions.isMessageChange
import com.xbot.kotogram.core.telegram.extensions.movingBlockedSender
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
internal fun AccountState.reduceChats(action: Any): AccountState {
    val reduced = peers.reduce(action)
    return if (reduced === peers) this else copy(peers = reduced)
}

@Suppress("LongMethod")
private fun PeersState.reduce(action: Any): PeersState = when (action) {
    is UpdateNewChat -> action.let { copy(chats = chats.putting(it.chat.id, it.chat)) }

    is UpdateChatTitle -> changingChat(action, UpdateChatTitle::chatId) { copy(title = it.title) }

    is UpdateChatPhoto -> changingChat(action, UpdateChatPhoto::chatId) { copy(photo = it.photo) }

    is UpdateChatAccentColors -> changingChat(action, UpdateChatAccentColors::chatId) {
        copy(
            accentColorId = it.accentColorId,
            backgroundCustomEmojiId = it.backgroundCustomEmojiId,
            upgradedGiftColors = it.upgradedGiftColors,
            profileAccentColorId = it.profileAccentColorId,
            profileBackgroundCustomEmojiId = it.profileBackgroundCustomEmojiId,
        )
    }

    is UpdateChatPermissions -> changingChat(action, UpdateChatPermissions::chatId) {
        copy(permissions = it.permissions)
    }

    is UpdateChatLastMessage -> changingChat(action, UpdateChatLastMessage::chatId) {
        copy(lastMessage = it.lastMessage, positions = it.positions)
    }

    is UpdateChatAddedToList -> changingChat(action, UpdateChatAddedToList::chatId) {
        copy(chatLists = chatLists.filter { list -> list != it.chatList } + it.chatList)
    }

    is UpdateChatRemovedFromList -> changingChat(action, UpdateChatRemovedFromList::chatId) {
        copy(
            chatLists = chatLists.filter { list ->
                list !=
                    it.chatList
            },
        )
    }

    is UpdateChatReadInbox -> changingChat(action, UpdateChatReadInbox::chatId) {
        copy(lastReadInboxMessageId = it.lastReadInboxMessageId, unreadCount = it.unreadCount)
    }

    is UpdateChatReadOutbox -> changingChat(action, UpdateChatReadOutbox::chatId) {
        copy(lastReadOutboxMessageId = it.lastReadOutboxMessageId)
    }

    is UpdateChatActionBar -> changingChat(action, UpdateChatActionBar::chatId) { copy(actionBar = it.actionBar) }

    is UpdateChatBusinessBotManageBar -> changingChat(action, UpdateChatBusinessBotManageBar::chatId) {
        copy(businessBotManageBar = it.businessBotManageBar)
    }

    is UpdateChatAvailableReactions -> changingChat(action, UpdateChatAvailableReactions::chatId) {
        copy(availableReactions = it.availableReactions)
    }

    is UpdateChatDraftMessage -> changingChat(action, UpdateChatDraftMessage::chatId) {
        copy(draftMessage = it.draftMessage, positions = it.positions)
    }

    is UpdateChatTextCompositionParameters -> changingChat(action, UpdateChatTextCompositionParameters::chatId) {
        copy(textCompositionParameters = it.textCompositionParameters)
    }

    is UpdateChatEmojiStatus -> changingChat(action, UpdateChatEmojiStatus::chatId) {
        copy(emojiStatus = it.emojiStatus)
    }

    is UpdateChatMessageSender -> changingChat(action, UpdateChatMessageSender::chatId) {
        copy(messageSenderId = it.messageSenderId)
    }

    is UpdateChatMessageAutoDeleteTime -> changingChat(action, UpdateChatMessageAutoDeleteTime::chatId) {
        copy(messageAutoDeleteTime = it.messageAutoDeleteTime)
    }

    is UpdateChatNotificationSettings -> changingChat(action, UpdateChatNotificationSettings::chatId) {
        copy(notificationSettings = it.notificationSettings)
    }

    is UpdateChatPendingJoinRequests -> changingChat(action, UpdateChatPendingJoinRequests::chatId) {
        copy(pendingJoinRequests = it.pendingJoinRequests)
    }

    is UpdateChatReplyMarkup -> changingChat(action, UpdateChatReplyMarkup::chatId) {
        copy(
            replyMarkupMessageId =
                it.replyMarkupMessage?.id ?: 0L,
        )
    }

    is UpdateChatBackground -> changingChat(action, UpdateChatBackground::chatId) { copy(background = it.background) }

    is UpdateChatTheme -> changingChat(action, UpdateChatTheme::chatId) { copy(theme = it.theme) }

    is UpdateChatUnreadMentionCount -> changingChat(action, UpdateChatUnreadMentionCount::chatId) {
        copy(unreadMentionCount = it.unreadMentionCount)
    }

    is UpdateChatUnreadReactionCount -> changingChat(action, UpdateChatUnreadReactionCount::chatId) {
        copy(unreadReactionCount = it.unreadReactionCount)
    }

    is UpdateChatUnreadPollVoteCount -> changingChat(action, UpdateChatUnreadPollVoteCount::chatId) {
        copy(unreadPollVoteCount = it.unreadPollVoteCount)
    }

    is UpdateChatVideoChat -> changingChat(action, UpdateChatVideoChat::chatId) { copy(videoChat = it.videoChat) }

    is UpdateChatDefaultDisableNotification -> changingChat(action, UpdateChatDefaultDisableNotification::chatId) {
        copy(defaultDisableNotification = it.defaultDisableNotification)
    }

    is UpdateChatHasProtectedContent -> changingChat(action, UpdateChatHasProtectedContent::chatId) {
        copy(hasProtectedContent = it.hasProtectedContent)
    }

    is UpdateChatIsTranslatable -> changingChat(action, UpdateChatIsTranslatable::chatId) {
        copy(isTranslatable = it.isTranslatable)
    }

    is UpdateChatIsMarkedAsUnread -> changingChat(action, UpdateChatIsMarkedAsUnread::chatId) {
        copy(isMarkedAsUnread = it.isMarkedAsUnread)
    }

    is UpdateChatViewAsTopics -> changingChat(action, UpdateChatViewAsTopics::chatId) {
        copy(viewAsTopics = it.viewAsTopics)
    }

    is UpdateChatBlockList -> chats[action.chatId].let { chat ->
        changingChat(action, UpdateChatBlockList::chatId) { copy(blockList = it.blockList) }
            .movingBlockedSender(chat?.sender(), was = chat?.blockList, now = action.blockList)
    }

    is UpdateChatHasScheduledMessages -> changingChat(action, UpdateChatHasScheduledMessages::chatId) {
        copy(hasScheduledMessages = it.hasScheduledMessages)
    }

    is UpdateChatHasWelcomeMessages -> changingChat(action, UpdateChatHasWelcomeMessages::chatId) {
        copy(hasWelcomeMessages = it.hasWelcomeMessages)
    }

    is UpdateChatPosition -> changingChat(action, UpdateChatPosition::chatId) { update ->
        val others = positions.filter { it.list != update.position.list }
        copy(positions = if (update.position.order == 0L) others else others + update.position)
    }

    is UpdateMessageMentionRead -> changingChat(action, UpdateMessageMentionRead::chatId) {
        copy(unreadMentionCount = it.unreadMentionCount)
    }.applyingToLastMessage(action)

    is UpdateMessageUnreadReactions -> changingChat(action, UpdateMessageUnreadReactions::chatId) {
        copy(unreadReactionCount = it.unreadReactionCount)
    }.applyingToLastMessage(action)

    is UpdateMessageContainsUnreadPollVotes -> changingChat(action, UpdateMessageContainsUnreadPollVotes::chatId) {
        copy(unreadPollVoteCount = it.unreadPollVoteCount)
    }.applyingToLastMessage(action)

    is Update if action.isMessageChange -> action.let { applyingToLastMessage(it) }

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
