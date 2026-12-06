package com.xbot.kotogram.core.telegram.peers

import arrow.core.Either
import com.xbot.kotogram.core.telegram.PagedList
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.ChatInviteLink
import io.xbot.tdlib.api.ChatInviteLinkCounts
import io.xbot.tdlib.api.ChatInviteLinkInfo
import io.xbot.tdlib.api.ChatInviteLinkMember
import io.xbot.tdlib.api.ChatInviteLinks
import io.xbot.tdlib.api.ChatJoinRequest
import io.xbot.tdlib.api.ChatJoinResult
import io.xbot.tdlib.api.StarSubscriptionPricing
import kotlinx.coroutines.flow.Flow

@Suppress("TooManyFunctions")
interface InviteLinkRepository {
    suspend fun createChatSubscriptionInviteLink(
        chatId: Long,
        name: String,
        subscriptionPricing: StarSubscriptionPricing,
    ): Either<TelegramError, ChatInviteLink>

    suspend fun editChatSubscriptionInviteLink(
        chatId: Long,
        inviteLink: String,
        name: String,
    ): Either<TelegramError, ChatInviteLink>

    fun chatInviteLinks(
        chatId: Long,
        creatorUserId: Long,
        isRevoked: Boolean,
    ): Flow<PagedList<ChatInviteLink>>

    suspend fun loadMoreChatInviteLinks(
        chatId: Long,
        creatorUserId: Long,
        isRevoked: Boolean,
    ): Either<TelegramError, Boolean>

    fun chatInviteLinkMembers(
        chatId: Long,
        inviteLink: String,
        onlyWithExpiredSubscription: Boolean,
    ): Flow<PagedList<ChatInviteLinkMember>>

    suspend fun loadMoreChatInviteLinkMembers(
        chatId: Long,
        inviteLink: String,
        onlyWithExpiredSubscription: Boolean,
    ): Either<TelegramError, Boolean>

    fun chatJoinRequests(
        chatId: Long,
        inviteLink: String,
        query: String,
    ): Flow<PagedList<ChatJoinRequest>>

    suspend fun loadMoreChatJoinRequests(
        chatId: Long,
        inviteLink: String,
        query: String,
    ): Either<TelegramError, Boolean>

    suspend fun replacePrimaryChatInviteLink(chatId: Long): Either<TelegramError, ChatInviteLink>

    suspend fun createChatInviteLink(
        chatId: Long,
        name: String,
        expirationDate: Int,
        memberLimit: Int,
        createsJoinRequest: Boolean,
    ): Either<TelegramError, ChatInviteLink>

    @Suppress("LongParameterList")
    suspend fun editChatInviteLink(
        chatId: Long,
        inviteLink: String,
        name: String,
        expirationDate: Int,
        memberLimit: Int,
        createsJoinRequest: Boolean,
    ): Either<TelegramError, ChatInviteLink>

    suspend fun getChatInviteLink(
        chatId: Long,
        inviteLink: String,
    ): Either<TelegramError, ChatInviteLink>

    suspend fun getChatInviteLinkCounts(chatId: Long): Either<TelegramError, ChatInviteLinkCounts>

    suspend fun revokeChatInviteLink(
        chatId: Long,
        inviteLink: String,
    ): Either<TelegramError, ChatInviteLinks>

    suspend fun deleteRevokedChatInviteLink(
        chatId: Long,
        inviteLink: String,
    ): Either<TelegramError, Unit>

    suspend fun deleteAllRevokedChatInviteLinks(
        chatId: Long,
        creatorUserId: Long,
    ): Either<TelegramError, Unit>

    suspend fun checkChatInviteLink(inviteLink: String): Either<TelegramError, ChatInviteLinkInfo>

    suspend fun joinChatByInviteLink(inviteLink: String): Either<TelegramError, ChatJoinResult>

    suspend fun processChatJoinRequest(
        chatId: Long,
        userId: Long,
        approve: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun processChatJoinRequests(
        chatId: Long,
        inviteLink: String,
        approve: Boolean,
    ): Either<TelegramError, Unit>
}
