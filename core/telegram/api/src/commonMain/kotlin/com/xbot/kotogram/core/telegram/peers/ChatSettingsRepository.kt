package com.xbot.kotogram.core.telegram.peers

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.ChatAvailableReactions
import io.xbot.tdlib.api.ChatPermissions
import io.xbot.tdlib.api.StarCount

@Suppress("TooManyFunctions")
interface ChatSettingsRepository {
    suspend fun setChatPermissions(
        chatId: Long,
        permissions: ChatPermissions,
    ): Either<TelegramError, Unit>

    suspend fun setChatSlowModeDelay(
        chatId: Long,
        slowModeDelay: Int,
    ): Either<TelegramError, Unit>

    suspend fun setChatAvailableReactions(
        chatId: Long,
        availableReactions: ChatAvailableReactions,
    ): Either<TelegramError, Unit>

    suspend fun setChatMessageAutoDeleteTime(
        chatId: Long,
        messageAutoDeleteTime: Int,
    ): Either<TelegramError, Unit>

    suspend fun toggleChatHasProtectedContent(
        chatId: Long,
        hasProtectedContent: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun processChatHasProtectedContentDisableRequest(
        chatId: Long,
        requestMessageId: Long,
        approve: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun toggleChatIsTranslatable(
        chatId: Long,
        isTranslatable: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun toggleChatViewAsTopics(
        chatId: Long,
        viewAsTopics: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun toggleChatDefaultDisableNotification(
        chatId: Long,
        defaultDisableNotification: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun setChatDiscussionGroup(
        chatId: Long,
        discussionChatId: Long,
    ): Either<TelegramError, Unit>

    suspend fun getSuitableDiscussionChats(): Either<TelegramError, List<Long>>

    suspend fun toggleSupergroupSignMessages(
        supergroupId: Long,
        signMessages: Boolean,
        showMessageSender: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun toggleSupergroupJoinToSendMessages(
        supergroupId: Long,
        joinToSendMessages: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun toggleSupergroupJoinByRequest(
        supergroupId: Long,
        joinByRequest: Boolean,
        guardBotUserId: Long,
        applyToInviteLinks: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun toggleSupergroupIsAllHistoryAvailable(
        supergroupId: Long,
        isAllHistoryAvailable: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun toggleSupergroupHasHiddenMembers(
        supergroupId: Long,
        hasHiddenMembers: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun toggleSupergroupHasAggressiveAntiSpamEnabled(
        supergroupId: Long,
        hasAggressiveAntiSpamEnabled: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun toggleSupergroupIsForum(
        supergroupId: Long,
        isForum: Boolean,
        hasForumTabs: Boolean,
        hasForumSidebar: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun toggleSupergroupIsBroadcastGroup(supergroupId: Long): Either<TelegramError, Unit>

    suspend fun toggleSupergroupHasAutomaticTranslation(
        supergroupId: Long,
        hasAutomaticTranslation: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun toggleSupergroupCanHaveSponsoredMessages(
        supergroupId: Long,
        canHaveSponsoredMessages: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun setSupergroupStickerSet(
        supergroupId: Long,
        stickerSetId: Long,
    ): Either<TelegramError, Unit>

    suspend fun setSupergroupCustomEmojiStickerSet(
        supergroupId: Long,
        customEmojiStickerSetId: Long,
    ): Either<TelegramError, Unit>

    suspend fun setSupergroupUnrestrictBoostCount(
        supergroupId: Long,
        unrestrictBoostCount: Int,
    ): Either<TelegramError, Unit>

    suspend fun setChatPaidMessageStarCount(
        chatId: Long,
        paidMessageStarCount: Long,
    ): Either<TelegramError, Unit>

    suspend fun getPaidMessageRevenue(userId: Long): Either<TelegramError, StarCount>

    suspend fun allowUnpaidMessagesFromUser(
        userId: Long,
        refundPayments: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun applyUnpaidMessagesToken(
        userId: Long,
        token: String,
    ): Either<TelegramError, Unit>
}
