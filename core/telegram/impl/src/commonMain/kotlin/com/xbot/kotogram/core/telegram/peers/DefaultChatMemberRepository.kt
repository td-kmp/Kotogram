package com.xbot.kotogram.core.telegram.peers

import arrow.core.Either
import com.xbot.kotogram.core.telegram.PagedList
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.adding
import com.xbot.kotogram.core.telegram.extensions.query
import com.xbot.kotogram.core.telegram.extensions.removing
import com.xbot.kotogram.core.telegram.extensions.replacing
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.takes
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.ListPage
import com.xbot.kotogram.core.telegram.store.PagedListLoader
import com.xbot.kotogram.core.telegram.store.SupergroupMembersKey
import io.xbot.tdlib.api.AddChatMember
import io.xbot.tdlib.api.AddChatMembers
import io.xbot.tdlib.api.BanChatMember
import io.xbot.tdlib.api.CanTransferOwnership
import io.xbot.tdlib.api.CanTransferOwnershipResult
import io.xbot.tdlib.api.ChatAdministrators
import io.xbot.tdlib.api.ChatJoinResult
import io.xbot.tdlib.api.ChatMember
import io.xbot.tdlib.api.ChatMemberStatus
import io.xbot.tdlib.api.ChatMembers
import io.xbot.tdlib.api.ChatMembersFilter
import io.xbot.tdlib.api.ChatTypeSupergroup
import io.xbot.tdlib.api.FailedToAddMembers
import io.xbot.tdlib.api.GetChatAdministrators
import io.xbot.tdlib.api.GetChatMember
import io.xbot.tdlib.api.GetChatOwnerAfterLeaving
import io.xbot.tdlib.api.GetSupergroupMembers
import io.xbot.tdlib.api.JoinChat
import io.xbot.tdlib.api.LeaveChat
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.MessageSenderChat
import io.xbot.tdlib.api.MessageSenderUser
import io.xbot.tdlib.api.SearchChatMembers
import io.xbot.tdlib.api.SetChatMemberStatus
import io.xbot.tdlib.api.SetChatMemberTag
import io.xbot.tdlib.api.SupergroupMembersFilter
import io.xbot.tdlib.api.TransferChatOwnership
import io.xbot.tdlib.api.User
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

// Adapted from Telegram iOS's PeerChannelMemberCategoriesContextsManager and TelegramCore's member requests.
@Suppress("TooManyFunctions")
internal class DefaultChatMemberRepository(
    private val store: AccountStore,
    private val client: TdClient,
    private val tokenizer: StringIndexTokenizer,
) : ChatMemberRepository {
    private val members = PagedListLoader(
        store = store,
        lists = { it.peerLists.supergroupMembers },
        withLists = { state, lists -> state.copy(peerLists = state.peerLists.copy(supergroupMembers = lists)) },
        id = ChatMember::memberId,
    ) { key, loaded ->
        val request = GetSupergroupMembers(
            supergroupId = key.supergroupId,
            filter = key.filter,
            offset = loaded.size,
            limit = PAGE,
        )
        client.request(request).map { ListPage(it.members, it.totalCount) }
    }

    override fun onlineMemberCount(chatId: Long): Flow<Int> = store.state
        .map { it.onlineMemberCounts[chatId] ?: 0 }
        .distinctUntilChanged()

    override fun supergroupMembers(
        supergroupId: Long,
        filter: SupergroupMembersFilter?,
    ): Flow<PagedList<ChatMember>> = members.view(SupergroupMembersKey(supergroupId, filter))

    override suspend fun loadMoreSupergroupMembers(
        supergroupId: Long,
        filter: SupergroupMembersFilter?,
    ): Either<TelegramError, Boolean> = members.loadMore(SupergroupMembersKey(supergroupId, filter))

    override suspend fun joinChat(chatId: Long): Either<TelegramError, ChatJoinResult> =
        client.request(JoinChat(chatId = chatId)).onRight { me()?.let { refreshMember(chatId, it) } }

    override suspend fun leaveChat(chatId: Long): Either<TelegramError, Unit> =
        client.request(LeaveChat(chatId = chatId)).map { me()?.let { refreshMember(chatId, it) } }

    override suspend fun addChatMember(
        chatId: Long,
        userId: Long,
        forwardLimit: Int,
    ): Either<TelegramError, FailedToAddMembers> =
        client.request(AddChatMember(chatId = chatId, userId = userId, forwardLimit = forwardLimit)).onRight {
            refreshMember(chatId, MessageSenderUser(userId = userId))
        }

    override suspend fun addChatMembers(
        chatId: Long,
        userIds: List<Long>,
    ): Either<TelegramError, FailedToAddMembers> =
        client.request(AddChatMembers(chatId = chatId, userIds = userIds)).onRight { failed ->
            val notAdded = failed.failedToAddMembers.mapTo(HashSet()) { it.userId }
            for (userId in userIds.filter { it !in notAdded }) refreshMember(chatId, MessageSenderUser(userId = userId))
        }

    override suspend fun setChatMemberStatus(
        chatId: Long,
        memberId: MessageSender,
        status: ChatMemberStatus,
    ): Either<TelegramError, Unit> =
        client.request(SetChatMemberStatus(chatId = chatId, memberId = memberId, status = status)).map {
            refreshMember(chatId, memberId)
        }

    override suspend fun setChatMemberTag(
        chatId: Long,
        userId: Long,
        tag: String,
    ): Either<TelegramError, Unit> = client.request(SetChatMemberTag(chatId = chatId, userId = userId, tag = tag)).map {
        refreshMember(chatId, MessageSenderUser(userId = userId))
    }

    override suspend fun banChatMember(
        chatId: Long,
        memberId: MessageSender,
        bannedUntilDate: Int,
        revokeMessages: Boolean,
    ): Either<TelegramError, Unit> = client.request(
        BanChatMember(
            chatId = chatId,
            memberId = memberId,
            bannedUntilDate = bannedUntilDate,
            revokeMessages = revokeMessages,
        ),
    ).map { refreshMember(chatId, memberId) }

    override suspend fun canTransferOwnership(): Either<TelegramError, CanTransferOwnershipResult> =
        client.request(CanTransferOwnership)

    override suspend fun transferChatOwnership(
        chatId: Long,
        userId: Long,
        password: String,
    ): Either<TelegramError, Unit> =
        client.request(TransferChatOwnership(chatId = chatId, userId = userId, password = password)).map {
            refreshMember(chatId, MessageSenderUser(userId = userId))
            me()?.let { refreshMember(chatId, it) }
        }

    override suspend fun getChatOwnerAfterLeaving(chatId: Long): Either<TelegramError, User> =
        client.request(GetChatOwnerAfterLeaving(chatId = chatId))

    override suspend fun getChatMember(
        chatId: Long,
        memberId: MessageSender,
    ): Either<TelegramError, ChatMember> = client.request(GetChatMember(chatId = chatId, memberId = memberId))

    override suspend fun searchChatMembers(
        chatId: Long,
        query: String,
        limit: Int,
        filter: ChatMembersFilter?,
    ): Either<TelegramError, ChatMembers> =
        client.request(SearchChatMembers(chatId = chatId, query = query, limit = limit, filter = filter))

    override suspend fun getChatAdministrators(chatId: Long): Either<TelegramError, ChatAdministrators> =
        client.request(GetChatAdministrators(chatId = chatId))

    private fun me(): MessageSender? =
        store.state.value.options.myUserId.takeIf { it != 0L }?.let { MessageSenderUser(userId = it) }

    private suspend fun refreshMember(
        chatId: Long,
        memberId: MessageSender,
    ) {
        val type = store.state.value.peers.chats[chatId]?.type as? ChatTypeSupergroup ?: return
        client.request(GetChatMember(chatId = chatId, memberId = memberId)).onRight { member ->
            val peers = store.state.value.peers
            val user = (member.memberId as? MessageSenderUser)?.let { peers.users[it.userId] }
            val indexTokens = when (val id = member.memberId) {
                is MessageSenderUser -> user?.let(tokenizer::indexTokens).orEmpty()

                is MessageSenderChat -> peers.chats[id.chatId]?.let { chat ->
                    val supergroupId = (chat.type as? ChatTypeSupergroup)?.supergroupId
                    tokenizer.indexTokens(
                        chat.title,
                        peers.supergroups[supergroupId]?.usernames?.activeUsernames.orEmpty(),
                    )
                }.orEmpty()
            }
            members.edit { key, list ->
                if (key.supergroupId == type.supergroupId) list.taking(member, key.filter, user, indexTokens) else list
            }
        }
    }

    // Adapted from Telegram iOS's ChannelMemberCategoryListContext.replayUpdates: a query is matched by name tokens.
    private fun PagedList<ChatMember>.taking(
        member: ChatMember,
        filter: SupergroupMembersFilter?,
        user: User?,
        indexTokens: List<String>,
    ): PagedList<ChatMember> {
        val query = filter.query()
        val isTaken = filter.takes(member, user) && (query.isEmpty() || tokenizer.matchesByTokens(indexTokens, query))
        return when {
            !isTaken -> removing { it.memberId == member.memberId }
            items.any { it.memberId == member.memberId } -> replacing(member, ChatMember::memberId)
            else -> adding(member, ChatMember::memberId)
        }
    }

    private companion object {
        const val PAGE = 50
    }
}
