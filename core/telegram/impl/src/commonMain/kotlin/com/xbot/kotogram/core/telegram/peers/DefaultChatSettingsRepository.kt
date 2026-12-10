package com.xbot.kotogram.core.telegram.peers

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.AllowUnpaidMessagesFromUser
import io.xbot.tdlib.api.ApplyUnpaidMessagesToken
import io.xbot.tdlib.api.ChatAvailableReactions
import io.xbot.tdlib.api.ChatPermissions
import io.xbot.tdlib.api.GetPaidMessageRevenue
import io.xbot.tdlib.api.GetSuitableDiscussionChats
import io.xbot.tdlib.api.ProcessChatHasProtectedContentDisableRequest
import io.xbot.tdlib.api.SetChatAvailableReactions
import io.xbot.tdlib.api.SetChatDiscussionGroup
import io.xbot.tdlib.api.SetChatMessageAutoDeleteTime
import io.xbot.tdlib.api.SetChatPaidMessageStarCount
import io.xbot.tdlib.api.SetChatPermissions
import io.xbot.tdlib.api.SetChatSlowModeDelay
import io.xbot.tdlib.api.SetSupergroupCustomEmojiStickerSet
import io.xbot.tdlib.api.SetSupergroupStickerSet
import io.xbot.tdlib.api.SetSupergroupUnrestrictBoostCount
import io.xbot.tdlib.api.StarCount
import io.xbot.tdlib.api.ToggleChatDefaultDisableNotification
import io.xbot.tdlib.api.ToggleChatHasProtectedContent
import io.xbot.tdlib.api.ToggleChatIsTranslatable
import io.xbot.tdlib.api.ToggleChatViewAsTopics
import io.xbot.tdlib.api.ToggleSupergroupCanHaveSponsoredMessages
import io.xbot.tdlib.api.ToggleSupergroupHasAggressiveAntiSpamEnabled
import io.xbot.tdlib.api.ToggleSupergroupHasAutomaticTranslation
import io.xbot.tdlib.api.ToggleSupergroupHasHiddenMembers
import io.xbot.tdlib.api.ToggleSupergroupIsAllHistoryAvailable
import io.xbot.tdlib.api.ToggleSupergroupIsBroadcastGroup
import io.xbot.tdlib.api.ToggleSupergroupIsForum
import io.xbot.tdlib.api.ToggleSupergroupJoinByRequest
import io.xbot.tdlib.api.ToggleSupergroupJoinToSendMessages
import io.xbot.tdlib.api.ToggleSupergroupSignMessages

// Adapted from the settings TelegramCore spreads over TelegramEngine.Peers (SlowMode, CopyProtection, ChannelBlacklist, ToggleChannelSignatures and others).
@Suppress("TooManyFunctions")
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultChatSettingsRepository(
    private val client: AccountClient,
) : ChatSettingsRepository {
    override suspend fun setChatPermissions(
        chatId: Long,
        permissions: ChatPermissions,
    ): Either<TelegramError, Unit> = client.request(
        SetChatPermissions(chatId = chatId, permissions = permissions),
    ).map { }

    override suspend fun setChatSlowModeDelay(
        chatId: Long,
        slowModeDelay: Int,
    ): Either<TelegramError, Unit> = client.request(
        SetChatSlowModeDelay(chatId = chatId, slowModeDelay = slowModeDelay),
    ).map { }

    override suspend fun setChatAvailableReactions(
        chatId: Long,
        availableReactions: ChatAvailableReactions,
    ): Either<TelegramError, Unit> = client.request(
        SetChatAvailableReactions(chatId = chatId, availableReactions = availableReactions),
    ).map { }

    override suspend fun setChatMessageAutoDeleteTime(
        chatId: Long,
        messageAutoDeleteTime: Int,
    ): Either<TelegramError, Unit> = client.request(
        SetChatMessageAutoDeleteTime(chatId = chatId, messageAutoDeleteTime = messageAutoDeleteTime),
    ).map { }

    override suspend fun toggleChatHasProtectedContent(
        chatId: Long,
        hasProtectedContent: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ToggleChatHasProtectedContent(chatId = chatId, hasProtectedContent = hasProtectedContent),
    ).map { }

    override suspend fun processChatHasProtectedContentDisableRequest(
        chatId: Long,
        requestMessageId: Long,
        approve: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ProcessChatHasProtectedContentDisableRequest(
            chatId = chatId,
            requestMessageId = requestMessageId,
            approve = approve,
        ),
    ).map { }

    override suspend fun toggleChatIsTranslatable(
        chatId: Long,
        isTranslatable: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ToggleChatIsTranslatable(chatId = chatId, isTranslatable = isTranslatable),
    ).map { }

    override suspend fun toggleChatViewAsTopics(
        chatId: Long,
        viewAsTopics: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ToggleChatViewAsTopics(chatId = chatId, viewAsTopics = viewAsTopics),
    ).map { }

    override suspend fun toggleChatDefaultDisableNotification(
        chatId: Long,
        defaultDisableNotification: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ToggleChatDefaultDisableNotification(chatId = chatId, defaultDisableNotification = defaultDisableNotification),
    ).map { }

    override suspend fun setChatDiscussionGroup(
        chatId: Long,
        discussionChatId: Long,
    ): Either<TelegramError, Unit> = client.request(
        SetChatDiscussionGroup(chatId = chatId, discussionChatId = discussionChatId),
    ).map { }

    override suspend fun getSuitableDiscussionChats(): Either<TelegramError, List<Long>> =
        client.request(GetSuitableDiscussionChats).map { it.chatIds }

    override suspend fun toggleSupergroupSignMessages(
        supergroupId: Long,
        signMessages: Boolean,
        showMessageSender: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ToggleSupergroupSignMessages(
            supergroupId = supergroupId,
            signMessages = signMessages,
            showMessageSender = showMessageSender,
        ),
    ).map { }

    override suspend fun toggleSupergroupJoinToSendMessages(
        supergroupId: Long,
        joinToSendMessages: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ToggleSupergroupJoinToSendMessages(supergroupId = supergroupId, joinToSendMessages = joinToSendMessages),
    ).map { }

    override suspend fun toggleSupergroupJoinByRequest(
        supergroupId: Long,
        joinByRequest: Boolean,
        guardBotUserId: Long,
        applyToInviteLinks: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ToggleSupergroupJoinByRequest(
            supergroupId = supergroupId,
            joinByRequest = joinByRequest,
            guardBotUserId = guardBotUserId,
            applyToInviteLinks = applyToInviteLinks,
        ),
    ).map { }

    override suspend fun toggleSupergroupIsAllHistoryAvailable(
        supergroupId: Long,
        isAllHistoryAvailable: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ToggleSupergroupIsAllHistoryAvailable(
            supergroupId = supergroupId,
            isAllHistoryAvailable = isAllHistoryAvailable,
        ),
    ).map { }

    override suspend fun toggleSupergroupHasHiddenMembers(
        supergroupId: Long,
        hasHiddenMembers: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ToggleSupergroupHasHiddenMembers(supergroupId = supergroupId, hasHiddenMembers = hasHiddenMembers),
    ).map { }

    override suspend fun toggleSupergroupHasAggressiveAntiSpamEnabled(
        supergroupId: Long,
        hasAggressiveAntiSpamEnabled: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ToggleSupergroupHasAggressiveAntiSpamEnabled(
            supergroupId = supergroupId,
            hasAggressiveAntiSpamEnabled = hasAggressiveAntiSpamEnabled,
        ),
    ).map { }

    override suspend fun toggleSupergroupIsForum(
        supergroupId: Long,
        isForum: Boolean,
        hasForumTabs: Boolean,
        hasForumSidebar: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ToggleSupergroupIsForum(
            supergroupId = supergroupId,
            isForum = isForum,
            hasForumTabs = hasForumTabs,
            hasForumSidebar = hasForumSidebar,
        ),
    ).map { }

    override suspend fun toggleSupergroupIsBroadcastGroup(supergroupId: Long): Either<TelegramError, Unit> =
        client.request(ToggleSupergroupIsBroadcastGroup(supergroupId = supergroupId)).map { }

    override suspend fun toggleSupergroupHasAutomaticTranslation(
        supergroupId: Long,
        hasAutomaticTranslation: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ToggleSupergroupHasAutomaticTranslation(
            supergroupId = supergroupId,
            hasAutomaticTranslation = hasAutomaticTranslation,
        ),
    ).map { }

    override suspend fun toggleSupergroupCanHaveSponsoredMessages(
        supergroupId: Long,
        canHaveSponsoredMessages: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        ToggleSupergroupCanHaveSponsoredMessages(
            supergroupId = supergroupId,
            canHaveSponsoredMessages = canHaveSponsoredMessages,
        ),
    ).map { }

    override suspend fun setSupergroupStickerSet(
        supergroupId: Long,
        stickerSetId: Long,
    ): Either<TelegramError, Unit> = client.request(
        SetSupergroupStickerSet(supergroupId = supergroupId, stickerSetId = stickerSetId),
    ).map { }

    override suspend fun setSupergroupCustomEmojiStickerSet(
        supergroupId: Long,
        customEmojiStickerSetId: Long,
    ): Either<TelegramError, Unit> = client.request(
        SetSupergroupCustomEmojiStickerSet(
            supergroupId = supergroupId,
            customEmojiStickerSetId = customEmojiStickerSetId,
        ),
    ).map { }

    override suspend fun setSupergroupUnrestrictBoostCount(
        supergroupId: Long,
        unrestrictBoostCount: Int,
    ): Either<TelegramError, Unit> = client.request(
        SetSupergroupUnrestrictBoostCount(supergroupId = supergroupId, unrestrictBoostCount = unrestrictBoostCount),
    ).map { }

    override suspend fun setChatPaidMessageStarCount(
        chatId: Long,
        paidMessageStarCount: Long,
    ): Either<TelegramError, Unit> = client.request(
        SetChatPaidMessageStarCount(chatId = chatId, paidMessageStarCount = paidMessageStarCount),
    ).map { }

    override suspend fun getPaidMessageRevenue(userId: Long): Either<TelegramError, StarCount> =
        client.request(GetPaidMessageRevenue(userId = userId))

    override suspend fun allowUnpaidMessagesFromUser(
        userId: Long,
        refundPayments: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        AllowUnpaidMessagesFromUser(userId = userId, refundPayments = refundPayments),
    ).map { }

    override suspend fun applyUnpaidMessagesToken(
        userId: Long,
        token: String,
    ): Either<TelegramError, Unit> = client.request(ApplyUnpaidMessagesToken(userId = userId, token = token)).map { }
}
