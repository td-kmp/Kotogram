package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.extensions.applying
import com.xbot.kotogram.core.telegram.extensions.changedMessageKey
import com.xbot.kotogram.core.telegram.extensions.onMessageChange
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
internal val ChatsReducer = reducer(AccountState::peers, { copy(peers = it) }) {
    on<UpdateNewChat> { copy(chats = chats.putting(it.chat.id, it.chat)) }

    onChat(UpdateChatTitle::chatId) { copy(title = it.title) }

    onChat(UpdateChatPhoto::chatId) { copy(photo = it.photo) }

    onChat(UpdateChatAccentColors::chatId) {
        copy(
            accentColorId = it.accentColorId,
            backgroundCustomEmojiId = it.backgroundCustomEmojiId,
            upgradedGiftColors = it.upgradedGiftColors,
            profileAccentColorId = it.profileAccentColorId,
            profileBackgroundCustomEmojiId = it.profileBackgroundCustomEmojiId,
        )
    }

    onChat(UpdateChatPermissions::chatId) { copy(permissions = it.permissions) }

    onChat(UpdateChatLastMessage::chatId) { copy(lastMessage = it.lastMessage, positions = it.positions) }

    onChat(UpdateChatAddedToList::chatId) {
        copy(chatLists = chatLists.filter { list -> list != it.chatList } + it.chatList)
    }

    onChat(UpdateChatRemovedFromList::chatId) { copy(chatLists = chatLists.filter { list -> list != it.chatList }) }

    onChat(UpdateChatReadInbox::chatId) {
        copy(lastReadInboxMessageId = it.lastReadInboxMessageId, unreadCount = it.unreadCount)
    }

    onChat(UpdateChatReadOutbox::chatId) { copy(lastReadOutboxMessageId = it.lastReadOutboxMessageId) }

    onChat(UpdateChatActionBar::chatId) { copy(actionBar = it.actionBar) }

    onChat(UpdateChatBusinessBotManageBar::chatId) { copy(businessBotManageBar = it.businessBotManageBar) }

    onChat(UpdateChatAvailableReactions::chatId) { copy(availableReactions = it.availableReactions) }

    onChat(UpdateChatDraftMessage::chatId) { copy(draftMessage = it.draftMessage, positions = it.positions) }

    onChat(UpdateChatTextCompositionParameters::chatId) {
        copy(textCompositionParameters = it.textCompositionParameters)
    }

    onChat(UpdateChatEmojiStatus::chatId) { copy(emojiStatus = it.emojiStatus) }

    onChat(UpdateChatMessageSender::chatId) { copy(messageSenderId = it.messageSenderId) }

    onChat(UpdateChatMessageAutoDeleteTime::chatId) { copy(messageAutoDeleteTime = it.messageAutoDeleteTime) }

    onChat(UpdateChatNotificationSettings::chatId) { copy(notificationSettings = it.notificationSettings) }

    onChat(UpdateChatPendingJoinRequests::chatId) { copy(pendingJoinRequests = it.pendingJoinRequests) }

    onChat(UpdateChatReplyMarkup::chatId) { copy(replyMarkupMessageId = it.replyMarkupMessage?.id ?: 0L) }

    onChat(UpdateChatBackground::chatId) { copy(background = it.background) }

    onChat(UpdateChatTheme::chatId) { copy(theme = it.theme) }

    onChat(UpdateChatUnreadMentionCount::chatId) { copy(unreadMentionCount = it.unreadMentionCount) }

    onChat(UpdateChatUnreadReactionCount::chatId) { copy(unreadReactionCount = it.unreadReactionCount) }

    onChat(UpdateChatUnreadPollVoteCount::chatId) { copy(unreadPollVoteCount = it.unreadPollVoteCount) }

    onChat(UpdateChatVideoChat::chatId) { copy(videoChat = it.videoChat) }

    onChat(UpdateChatDefaultDisableNotification::chatId) {
        copy(defaultDisableNotification = it.defaultDisableNotification)
    }

    onChat(UpdateChatHasProtectedContent::chatId) { copy(hasProtectedContent = it.hasProtectedContent) }

    onChat(UpdateChatIsTranslatable::chatId) { copy(isTranslatable = it.isTranslatable) }

    onChat(UpdateChatIsMarkedAsUnread::chatId) { copy(isMarkedAsUnread = it.isMarkedAsUnread) }

    onChat(UpdateChatViewAsTopics::chatId) { copy(viewAsTopics = it.viewAsTopics) }

    onChat(UpdateChatBlockList::chatId) { copy(blockList = it.blockList) }

    onChat(UpdateChatHasScheduledMessages::chatId) { copy(hasScheduledMessages = it.hasScheduledMessages) }

    onChat(UpdateChatHasWelcomeMessages::chatId) { copy(hasWelcomeMessages = it.hasWelcomeMessages) }

    onChat(UpdateChatPosition::chatId) { update ->
        val others = positions.filter { it.list != update.position.list }
        copy(positions = if (update.position.order == 0L) others else others + update.position)
    }

    onChat(UpdateMessageMentionRead::chatId) { copy(unreadMentionCount = it.unreadMentionCount) }

    onChat(UpdateMessageUnreadReactions::chatId) { copy(unreadReactionCount = it.unreadReactionCount) }

    onChat(UpdateMessageContainsUnreadPollVotes::chatId) { copy(unreadPollVoteCount = it.unreadPollVoteCount) }

    onMessageChange { applyingToLastMessage(it) }
}

// Adapted from Redux Toolkit's entity adapter, updateOne: an update of one chat, found by its id.
private inline fun <reified A : Any> ReducerBuilder<PeersState>.onChat(
    noinline chatId: (A) -> Long,
    noinline change: Chat.(A) -> Chat,
) = on<A> { update -> changing(chatId(update)) { it.change(update) } }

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
