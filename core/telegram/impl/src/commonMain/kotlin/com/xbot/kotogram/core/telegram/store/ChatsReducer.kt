package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.extensions.applying
import com.xbot.kotogram.core.telegram.extensions.changedMessageKey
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
import io.xbot.tdlib.api.UpdateMessageMentionRead
import io.xbot.tdlib.api.UpdateMessageUnreadReactions
import io.xbot.tdlib.api.UpdateNewChat

// Adapted from TDLib's getting-started guide: every updateChat* goes into the app's copy of its chat.
internal object ChatsReducer {
    @Suppress("LongMethod")
    fun reduce(
        state: AccountState,
        update: Update,
    ): AccountState = when (update) {
        is UpdateNewChat -> state.copy(
            peers = state.peers.copy(chats = state.peers.chats.putting(update.chat.id, update.chat)),
        )

        is UpdateChatTitle -> state.changing(update.chatId) { it.copy(title = update.title) }

        is UpdateChatPhoto -> state.changing(update.chatId) { it.copy(photo = update.photo) }

        is UpdateChatAccentColors -> state.changing(update.chatId) {
            it.copy(
                accentColorId = update.accentColorId,
                backgroundCustomEmojiId = update.backgroundCustomEmojiId,
                upgradedGiftColors = update.upgradedGiftColors,
                profileAccentColorId = update.profileAccentColorId,
                profileBackgroundCustomEmojiId = update.profileBackgroundCustomEmojiId,
            )
        }

        is UpdateChatPermissions -> state.changing(update.chatId) { it.copy(permissions = update.permissions) }

        is UpdateChatLastMessage -> state.changing(update.chatId) {
            it.copy(lastMessage = update.lastMessage, positions = update.positions)
        }

        is UpdateChatPosition -> state.changing(update.chatId) { chat ->
            val others = chat.positions.filter { it.list != update.position.list }
            chat.copy(positions = if (update.position.order == 0L) others else others + update.position)
        }

        is UpdateChatAddedToList -> state.changing(update.chatId) {
            it.copy(chatLists = it.chatLists.filter { list -> list != update.chatList } + update.chatList)
        }

        is UpdateChatRemovedFromList -> state.changing(update.chatId) {
            it.copy(chatLists = it.chatLists.filter { list -> list != update.chatList })
        }

        is UpdateChatReadInbox -> state.changing(update.chatId) {
            it.copy(lastReadInboxMessageId = update.lastReadInboxMessageId, unreadCount = update.unreadCount)
        }

        is UpdateChatReadOutbox -> state.changing(update.chatId) {
            it.copy(lastReadOutboxMessageId = update.lastReadOutboxMessageId)
        }

        is UpdateChatActionBar -> state.changing(update.chatId) { it.copy(actionBar = update.actionBar) }

        is UpdateChatBusinessBotManageBar -> state.changing(update.chatId) {
            it.copy(businessBotManageBar = update.businessBotManageBar)
        }

        is UpdateChatAvailableReactions -> state.changing(update.chatId) {
            it.copy(availableReactions = update.availableReactions)
        }

        is UpdateChatDraftMessage -> state.changing(update.chatId) {
            it.copy(draftMessage = update.draftMessage, positions = update.positions)
        }

        is UpdateChatTextCompositionParameters -> state.changing(update.chatId) {
            it.copy(textCompositionParameters = update.textCompositionParameters)
        }

        is UpdateChatEmojiStatus -> state.changing(update.chatId) { it.copy(emojiStatus = update.emojiStatus) }

        is UpdateChatMessageSender -> state.changing(update.chatId) {
            it.copy(messageSenderId = update.messageSenderId)
        }

        is UpdateChatMessageAutoDeleteTime -> state.changing(update.chatId) {
            it.copy(messageAutoDeleteTime = update.messageAutoDeleteTime)
        }

        is UpdateChatNotificationSettings -> state.changing(update.chatId) {
            it.copy(notificationSettings = update.notificationSettings)
        }

        is UpdateChatPendingJoinRequests -> state.changing(update.chatId) {
            it.copy(pendingJoinRequests = update.pendingJoinRequests)
        }

        is UpdateChatReplyMarkup -> state.changing(update.chatId) {
            it.copy(replyMarkupMessageId = update.replyMarkupMessage?.id ?: 0L)
        }

        is UpdateChatBackground -> state.changing(update.chatId) { it.copy(background = update.background) }

        is UpdateChatTheme -> state.changing(update.chatId) { it.copy(theme = update.theme) }

        is UpdateChatUnreadMentionCount -> state.changing(update.chatId) {
            it.copy(unreadMentionCount = update.unreadMentionCount)
        }

        is UpdateChatUnreadReactionCount -> state.changing(update.chatId) {
            it.copy(unreadReactionCount = update.unreadReactionCount)
        }

        is UpdateChatUnreadPollVoteCount -> state.changing(update.chatId) {
            it.copy(unreadPollVoteCount = update.unreadPollVoteCount)
        }

        is UpdateChatVideoChat -> state.changing(update.chatId) { it.copy(videoChat = update.videoChat) }

        is UpdateChatDefaultDisableNotification -> state.changing(update.chatId) {
            it.copy(defaultDisableNotification = update.defaultDisableNotification)
        }

        is UpdateChatHasProtectedContent -> state.changing(update.chatId) {
            it.copy(hasProtectedContent = update.hasProtectedContent)
        }

        is UpdateChatIsTranslatable -> state.changing(update.chatId) { it.copy(isTranslatable = update.isTranslatable) }

        is UpdateChatIsMarkedAsUnread -> state.changing(update.chatId) {
            it.copy(isMarkedAsUnread = update.isMarkedAsUnread)
        }

        is UpdateChatViewAsTopics -> state.changing(update.chatId) { it.copy(viewAsTopics = update.viewAsTopics) }

        is UpdateChatBlockList -> state.changing(update.chatId) { it.copy(blockList = update.blockList) }

        is UpdateChatHasScheduledMessages -> state.changing(update.chatId) {
            it.copy(hasScheduledMessages = update.hasScheduledMessages)
        }

        is UpdateChatHasWelcomeMessages -> state.changing(update.chatId) {
            it.copy(hasWelcomeMessages = update.hasWelcomeMessages)
        }

        is UpdateMessageMentionRead -> state.changing(update.chatId) {
            it.copy(unreadMentionCount = update.unreadMentionCount, lastMessage = it.lastMessage?.applying(update))
        }

        is UpdateMessageUnreadReactions -> state.changing(update.chatId) {
            it.copy(unreadReactionCount = update.unreadReactionCount, lastMessage = it.lastMessage?.applying(update))
        }

        else -> state.applyingToLastMessage(update)
    }

    private fun AccountState.applyingToLastMessage(update: Update): AccountState {
        val key = update.changedMessageKey() ?: return this
        return changing(key.chatId) { chat ->
            val last = chat.lastMessage
            if (last?.id == key.messageId) chat.copy(lastMessage = last.applying(update)) else chat
        }
    }

    private inline fun AccountState.changing(
        chatId: Long,
        change: (Chat) -> Chat,
    ): AccountState {
        val chat = peers.chats[chatId] ?: return this
        return copy(peers = peers.copy(chats = peers.chats.putting(chatId, change(chat))))
    }
}
