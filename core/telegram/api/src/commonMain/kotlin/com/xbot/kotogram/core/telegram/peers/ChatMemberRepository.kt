package com.xbot.kotogram.core.telegram.peers

import arrow.core.Either
import com.xbot.kotogram.core.telegram.PagedList
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.CanTransferOwnershipResult
import io.xbot.tdlib.api.ChatAdministrators
import io.xbot.tdlib.api.ChatJoinResult
import io.xbot.tdlib.api.ChatMember
import io.xbot.tdlib.api.ChatMemberStatus
import io.xbot.tdlib.api.ChatMembers
import io.xbot.tdlib.api.ChatMembersFilter
import io.xbot.tdlib.api.FailedToAddMembers
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.SupergroupMembersFilter
import io.xbot.tdlib.api.User
import kotlinx.coroutines.flow.Flow

@Suppress("TooManyFunctions")
interface ChatMemberRepository {
    fun onlineMemberCount(chatId: Long): Flow<Int>

    fun supergroupMembers(
        supergroupId: Long,
        filter: SupergroupMembersFilter?,
    ): Flow<PagedList<ChatMember>>

    suspend fun loadMoreSupergroupMembers(
        supergroupId: Long,
        filter: SupergroupMembersFilter?,
    ): Either<TelegramError, Boolean>

    suspend fun joinChat(chatId: Long): Either<TelegramError, ChatJoinResult>

    suspend fun leaveChat(chatId: Long): Either<TelegramError, Unit>

    suspend fun addChatMember(
        chatId: Long,
        userId: Long,
        forwardLimit: Int,
    ): Either<TelegramError, FailedToAddMembers>

    suspend fun addChatMembers(
        chatId: Long,
        userIds: List<Long>,
    ): Either<TelegramError, FailedToAddMembers>

    suspend fun setChatMemberStatus(
        chatId: Long,
        memberId: MessageSender,
        status: ChatMemberStatus,
    ): Either<TelegramError, Unit>

    suspend fun setChatMemberTag(
        chatId: Long,
        userId: Long,
        tag: String,
    ): Either<TelegramError, Unit>

    suspend fun banChatMember(
        chatId: Long,
        memberId: MessageSender,
        bannedUntilDate: Int,
        revokeMessages: Boolean,
    ): Either<TelegramError, Unit>

    suspend fun canTransferOwnership(): Either<TelegramError, CanTransferOwnershipResult>

    suspend fun transferChatOwnership(
        chatId: Long,
        userId: Long,
        password: String,
    ): Either<TelegramError, Unit>

    suspend fun getChatOwnerAfterLeaving(chatId: Long): Either<TelegramError, User>

    suspend fun getChatMember(
        chatId: Long,
        memberId: MessageSender,
    ): Either<TelegramError, ChatMember>

    suspend fun searchChatMembers(
        chatId: Long,
        query: String,
        limit: Int,
        filter: ChatMembersFilter?,
    ): Either<TelegramError, ChatMembers>

    suspend fun getChatAdministrators(chatId: Long): Either<TelegramError, ChatAdministrators>
}
