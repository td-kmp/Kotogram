package com.xbot.kotogram.core.telegram.peers

import arrow.core.Either
import com.xbot.kotogram.core.telegram.PagedList
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.extensions.adding
import com.xbot.kotogram.core.telegram.extensions.cleared
import com.xbot.kotogram.core.telegram.extensions.removing
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.ChatInviteLinkMembersKey
import com.xbot.kotogram.core.telegram.store.ChatInviteLinksKey
import com.xbot.kotogram.core.telegram.store.ChatJoinRequestsKey
import com.xbot.kotogram.core.telegram.store.ListPage
import com.xbot.kotogram.core.telegram.store.PagedListLoader
import io.xbot.tdlib.api.ChatInviteLink
import io.xbot.tdlib.api.ChatInviteLinkCounts
import io.xbot.tdlib.api.ChatInviteLinkInfo
import io.xbot.tdlib.api.ChatInviteLinkMember
import io.xbot.tdlib.api.ChatInviteLinks
import io.xbot.tdlib.api.ChatJoinRequest
import io.xbot.tdlib.api.ChatJoinResult
import io.xbot.tdlib.api.CheckChatInviteLink
import io.xbot.tdlib.api.CreateChatInviteLink
import io.xbot.tdlib.api.CreateChatSubscriptionInviteLink
import io.xbot.tdlib.api.DeleteAllRevokedChatInviteLinks
import io.xbot.tdlib.api.DeleteRevokedChatInviteLink
import io.xbot.tdlib.api.EditChatInviteLink
import io.xbot.tdlib.api.EditChatSubscriptionInviteLink
import io.xbot.tdlib.api.GetChatInviteLink
import io.xbot.tdlib.api.GetChatInviteLinkCounts
import io.xbot.tdlib.api.GetChatInviteLinkMembers
import io.xbot.tdlib.api.GetChatInviteLinks
import io.xbot.tdlib.api.GetChatJoinRequests
import io.xbot.tdlib.api.JoinChatByInviteLink
import io.xbot.tdlib.api.ProcessChatJoinRequest
import io.xbot.tdlib.api.ProcessChatJoinRequests
import io.xbot.tdlib.api.ReplacePrimaryChatInviteLink
import io.xbot.tdlib.api.RevokeChatInviteLink
import io.xbot.tdlib.api.StarSubscriptionPricing
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.Flow

// Adapted from TelegramCore's PeerExportedInvitationsContext, PeerInvitationImportersContext and JoinLink.
@Suppress("TooManyFunctions")
internal class DefaultInviteLinkRepository(
    store: AccountStore,
    private val client: TdClient,
) : InviteLinkRepository {
    private val links = PagedListLoader(
        store = store,
        lists = { it.peerLists.chatInviteLinks },
        withLists = { state, lists -> state.copy(peerLists = state.peerLists.copy(chatInviteLinks = lists)) },
        id = ChatInviteLink::inviteLink,
    ) { key, loaded ->
        val last = loaded.lastOrNull()
        val request = GetChatInviteLinks(
            chatId = key.chatId,
            creatorUserId = key.creatorUserId,
            isRevoked = key.isRevoked,
            offsetDate = last?.date ?: 0,
            offsetInviteLink = last?.inviteLink.orEmpty(),
            limit = PAGE,
        )
        client.request(request).map { ListPage(it.inviteLinks, it.totalCount) }
    }

    private val linkMembers = PagedListLoader(
        store = store,
        lists = { it.peerLists.chatInviteLinkMembers },
        withLists = { state, lists -> state.copy(peerLists = state.peerLists.copy(chatInviteLinkMembers = lists)) },
        id = ChatInviteLinkMember::userId,
    ) { key, loaded ->
        val request = GetChatInviteLinkMembers(
            chatId = key.chatId,
            inviteLink = key.inviteLink,
            onlyWithExpiredSubscription = key.onlyWithExpiredSubscription,
            offsetMember = loaded.lastOrNull(),
            limit = PAGE,
        )
        client.request(request).map { ListPage(it.members, it.totalCount) }
    }

    private val joinRequests = PagedListLoader(
        store = store,
        lists = { it.peerLists.chatJoinRequests },
        withLists = { state, lists -> state.copy(peerLists = state.peerLists.copy(chatJoinRequests = lists)) },
        id = ChatJoinRequest::userId,
    ) { key, loaded ->
        val request = GetChatJoinRequests(
            chatId = key.chatId,
            inviteLink = key.inviteLink,
            query = key.query,
            offsetRequest = loaded.lastOrNull(),
            limit = PAGE,
        )
        client.request(request).map { ListPage(it.requests, it.totalCount) }
    }

    override fun chatInviteLinks(
        chatId: Long,
        creatorUserId: Long,
        isRevoked: Boolean,
    ): Flow<PagedList<ChatInviteLink>> = links.view(ChatInviteLinksKey(chatId, creatorUserId, isRevoked))

    override suspend fun loadMoreChatInviteLinks(
        chatId: Long,
        creatorUserId: Long,
        isRevoked: Boolean,
    ): Either<TelegramError, Boolean> = links.loadMore(ChatInviteLinksKey(chatId, creatorUserId, isRevoked))

    override fun chatInviteLinkMembers(
        chatId: Long,
        inviteLink: String,
        onlyWithExpiredSubscription: Boolean,
    ): Flow<PagedList<ChatInviteLinkMember>> =
        linkMembers.view(ChatInviteLinkMembersKey(chatId, inviteLink, onlyWithExpiredSubscription))

    override suspend fun loadMoreChatInviteLinkMembers(
        chatId: Long,
        inviteLink: String,
        onlyWithExpiredSubscription: Boolean,
    ): Either<TelegramError, Boolean> =
        linkMembers.loadMore(ChatInviteLinkMembersKey(chatId, inviteLink, onlyWithExpiredSubscription))

    override fun chatJoinRequests(
        chatId: Long,
        inviteLink: String,
        query: String,
    ): Flow<PagedList<ChatJoinRequest>> = joinRequests.view(ChatJoinRequestsKey(chatId, inviteLink, query))

    override suspend fun loadMoreChatJoinRequests(
        chatId: Long,
        inviteLink: String,
        query: String,
    ): Either<TelegramError, Boolean> = joinRequests.loadMore(ChatJoinRequestsKey(chatId, inviteLink, query))

    override suspend fun createChatSubscriptionInviteLink(
        chatId: Long,
        name: String,
        subscriptionPricing: StarSubscriptionPricing,
    ): Either<TelegramError, ChatInviteLink> = client.request(
        CreateChatSubscriptionInviteLink(chatId = chatId, name = name, subscriptionPricing = subscriptionPricing),
    ).onRight { applying(chatId, [it]) }

    override suspend fun editChatSubscriptionInviteLink(
        chatId: Long,
        inviteLink: String,
        name: String,
    ): Either<TelegramError, ChatInviteLink> =
        client.request(EditChatSubscriptionInviteLink(chatId = chatId, inviteLink = inviteLink, name = name)).onRight {
            applying(chatId, [it])
        }

    override suspend fun replacePrimaryChatInviteLink(chatId: Long): Either<TelegramError, ChatInviteLink> =
        client.request(ReplacePrimaryChatInviteLink(chatId = chatId)).onRight { primary ->
            links.edit { key, list ->
                if (key == ChatInviteLinksKey(chatId, primary.creatorUserId, isRevoked = false)) {
                    list.removing { it.isPrimary }.adding(primary, ChatInviteLink::inviteLink)
                } else {
                    list
                }
            }
            links.refresh { it.chatId == chatId && it.isRevoked }
        }

    override suspend fun createChatInviteLink(
        chatId: Long,
        name: String,
        expirationDate: Int,
        memberLimit: Int,
        createsJoinRequest: Boolean,
    ): Either<TelegramError, ChatInviteLink> = client.request(
        CreateChatInviteLink(
            chatId = chatId,
            name = name,
            expirationDate = expirationDate,
            memberLimit = memberLimit,
            createsJoinRequest = createsJoinRequest,
        ),
    ).onRight { applying(chatId, [it]) }

    override suspend fun editChatInviteLink(
        chatId: Long,
        inviteLink: String,
        name: String,
        expirationDate: Int,
        memberLimit: Int,
        createsJoinRequest: Boolean,
    ): Either<TelegramError, ChatInviteLink> = client.request(
        EditChatInviteLink(
            chatId = chatId,
            inviteLink = inviteLink,
            name = name,
            expirationDate = expirationDate,
            memberLimit = memberLimit,
            createsJoinRequest = createsJoinRequest,
        ),
    ).onRight { applying(chatId, [it]) }

    override suspend fun getChatInviteLink(
        chatId: Long,
        inviteLink: String,
    ): Either<TelegramError, ChatInviteLink> =
        client.request(GetChatInviteLink(chatId = chatId, inviteLink = inviteLink))

    override suspend fun getChatInviteLinkCounts(chatId: Long): Either<TelegramError, ChatInviteLinkCounts> =
        client.request(GetChatInviteLinkCounts(chatId = chatId))

    override suspend fun revokeChatInviteLink(
        chatId: Long,
        inviteLink: String,
    ): Either<TelegramError, ChatInviteLinks> =
        client.request(RevokeChatInviteLink(chatId = chatId, inviteLink = inviteLink)).onRight {
            applying(chatId, it.inviteLinks)
        }

    override suspend fun deleteRevokedChatInviteLink(
        chatId: Long,
        inviteLink: String,
    ): Either<TelegramError, Unit> =
        client.request(DeleteRevokedChatInviteLink(chatId = chatId, inviteLink = inviteLink)).map {
            links.edit { key, list ->
                if (key.chatId == chatId && key.isRevoked) list.removing { it.inviteLink == inviteLink } else list
            }
        }

    override suspend fun deleteAllRevokedChatInviteLinks(
        chatId: Long,
        creatorUserId: Long,
    ): Either<TelegramError, Unit> =
        client.request(DeleteAllRevokedChatInviteLinks(chatId = chatId, creatorUserId = creatorUserId)).map {
            links.edit { key, list ->
                if (key == ChatInviteLinksKey(chatId, creatorUserId, isRevoked = true)) list.cleared() else list
            }
        }

    override suspend fun checkChatInviteLink(inviteLink: String): Either<TelegramError, ChatInviteLinkInfo> =
        client.request(CheckChatInviteLink(inviteLink = inviteLink))

    override suspend fun joinChatByInviteLink(inviteLink: String): Either<TelegramError, ChatJoinResult> =
        client.request(JoinChatByInviteLink(inviteLink = inviteLink))

    override suspend fun processChatJoinRequest(
        chatId: Long,
        userId: Long,
        approve: Boolean,
    ): Either<TelegramError, Unit> =
        client.request(ProcessChatJoinRequest(chatId = chatId, userId = userId, approve = approve)).map {
            joinRequests.edit { key, list -> if (key.chatId == chatId) list.removing { it.userId == userId } else list }
        }

    override suspend fun processChatJoinRequests(
        chatId: Long,
        inviteLink: String,
        approve: Boolean,
    ): Either<TelegramError, Unit> =
        client.request(ProcessChatJoinRequests(chatId = chatId, inviteLink = inviteLink, approve = approve)).map {
            joinRequests.edit { key, list ->
                if (key.chatId == chatId &&
                    (inviteLink.isEmpty() || key.inviteLink == inviteLink)
                ) list.cleared() else list
            }
            joinRequests.refresh { it.chatId == chatId && it.inviteLink.isEmpty() && inviteLink.isNotEmpty() }
        }

    private fun applying(
        chatId: Long,
        changed: List<ChatInviteLink>,
    ) = links.edit { key, list ->
        changed.filter { key.chatId == chatId && it.creatorUserId == key.creatorUserId }.fold(list) { edited, link ->
            if (link.isRevoked == key.isRevoked) {
                edited.adding(link, ChatInviteLink::inviteLink)
            } else {
                edited.removing { it.inviteLink == link.inviteLink }
            }
        }
    }

    private companion object {
        const val PAGE = 50
    }
}
