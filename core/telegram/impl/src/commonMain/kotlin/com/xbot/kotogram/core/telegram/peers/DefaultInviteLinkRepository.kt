package com.xbot.kotogram.core.telegram.peers

import arrow.core.Either
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorInsertPosition.Head
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Batch
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Inserted
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Invalidate
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Removed
import com.jamal_aliev.paginator.cursor.cache.reactive.CursorReactiveEvent.Updated
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.listContext
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.InviteLinksAction
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.ChatInviteLink
import io.xbot.tdlib.api.ChatInviteLinkCounts
import io.xbot.tdlib.api.ChatInviteLinkInfo
import io.xbot.tdlib.api.ChatInviteLinkMember
import io.xbot.tdlib.api.ChatInviteLinkMembers
import io.xbot.tdlib.api.ChatInviteLinks
import io.xbot.tdlib.api.ChatJoinRequest
import io.xbot.tdlib.api.ChatJoinRequests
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
import kotlinx.coroutines.CoroutineScope

// Adapted from TelegramCore's PeerExportedInvitationsContext, PeerInvitationImportersContext and JoinLink.
@Suppress("TooManyFunctions")
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultInviteLinkRepository(
    private val store: AccountStore,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val client: TdClient,
) : InviteLinkRepository {
    override fun chatInviteLinksContext(
        chatId: Long,
        creatorUserId: Long,
        isRevoked: Boolean,
    ): PagedContext<ChatInviteLink, ChatInviteLinks> = store.listContext(
        scope = scope,
        load = { loaded ->
            val last = loaded.last
            client.request(
                GetChatInviteLinks(chatId, creatorUserId, isRevoked, last?.date ?: 0, last?.inviteLink.orEmpty(), PAGE),
            )
        },
        items = ChatInviteLinks::inviteLinks,
        identity = ChatInviteLink::inviteLink,
        totalCount = ChatInviteLinks::totalCount,
    ) {
        on<InviteLinksAction.Changed> { changed ->
            val links = changed.links.filter { changed.chatId == chatId && it.creatorUserId == creatorUserId }
            val events = links.mapNotNull { link ->
                when {
                    link.isRevoked != isRevoked -> if (link.inviteLink in this) Removed(link.inviteLink) else null
                    link.inviteLink in this -> Updated(link)
                    else -> Inserted(link, Head)
                }
            }
            if (events.isEmpty()) null else Batch(events)
        }
        on<InviteLinksAction.Reset> { if (it.chatId == chatId) Invalidate else null }
        on<InviteLinksAction.RevokedDeleted> { if (it.chatId == chatId && isRevoked) Removed(it.inviteLink) else null }
    }

    override fun chatInviteLinkMembersContext(
        chatId: Long,
        inviteLink: String,
        onlyWithExpiredSubscription: Boolean,
    ): PagedContext<ChatInviteLinkMember, ChatInviteLinkMembers> = store.listContext(
        scope = scope,
        load = {
            client.request(GetChatInviteLinkMembers(chatId, inviteLink, onlyWithExpiredSubscription, it.last, PAGE))
        },
        items = ChatInviteLinkMembers::members,
        identity = ChatInviteLinkMember::userId,
        totalCount = ChatInviteLinkMembers::totalCount,
    )

    override fun chatJoinRequestsContext(
        chatId: Long,
        inviteLink: String,
        query: String,
    ): PagedContext<ChatJoinRequest, ChatJoinRequests> = store.listContext(
        scope = scope,
        load = { client.request(GetChatJoinRequests(chatId, inviteLink, query, it.last, PAGE)) },
        items = ChatJoinRequests::requests,
        identity = ChatJoinRequest::userId,
        totalCount = ChatJoinRequests::totalCount,
    ) {
        on<InviteLinksAction.JoinRequestProcessed> { if (it.chatId == chatId) Removed(it.userId) else null }
        on<InviteLinksAction.JoinRequestsProcessed> { processed ->
            val isThisList =
                processed.inviteLink.isEmpty() || processed.inviteLink == inviteLink || inviteLink.isEmpty()
            if (processed.chatId == chatId && isThisList) Invalidate else null
        }
    }

    override suspend fun createChatSubscriptionInviteLink(
        chatId: Long,
        name: String,
        subscriptionPricing: StarSubscriptionPricing,
    ): Either<TelegramError, ChatInviteLink> = client.request(
        CreateChatSubscriptionInviteLink(chatId = chatId, name = name, subscriptionPricing = subscriptionPricing),
    ).onRight { store.dispatch(InviteLinksAction.Changed(chatId, [it])) }

    override suspend fun editChatSubscriptionInviteLink(
        chatId: Long,
        inviteLink: String,
        name: String,
    ): Either<TelegramError, ChatInviteLink> =
        client.request(EditChatSubscriptionInviteLink(chatId = chatId, inviteLink = inviteLink, name = name)).onRight {
            store.dispatch(InviteLinksAction.Changed(chatId, [it]))
        }

    override suspend fun replacePrimaryChatInviteLink(chatId: Long): Either<TelegramError, ChatInviteLink> =
        client.request(ReplacePrimaryChatInviteLink(chatId = chatId)).onRight {
            store.dispatch(InviteLinksAction.Reset(chatId))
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
    ).onRight { store.dispatch(InviteLinksAction.Changed(chatId, [it])) }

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
    ).onRight { store.dispatch(InviteLinksAction.Changed(chatId, [it])) }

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
            store.dispatch(InviteLinksAction.Changed(chatId, it.inviteLinks))
        }

    override suspend fun deleteRevokedChatInviteLink(
        chatId: Long,
        inviteLink: String,
    ): Either<TelegramError, Unit> =
        client.request(DeleteRevokedChatInviteLink(chatId = chatId, inviteLink = inviteLink)).map {
            store.dispatch(InviteLinksAction.RevokedDeleted(chatId, inviteLink))
        }

    override suspend fun deleteAllRevokedChatInviteLinks(
        chatId: Long,
        creatorUserId: Long,
    ): Either<TelegramError, Unit> =
        client.request(DeleteAllRevokedChatInviteLinks(chatId = chatId, creatorUserId = creatorUserId)).map {
            store.dispatch(InviteLinksAction.Reset(chatId))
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
            store.dispatch(InviteLinksAction.JoinRequestProcessed(chatId, userId))
        }

    override suspend fun processChatJoinRequests(
        chatId: Long,
        inviteLink: String,
        approve: Boolean,
    ): Either<TelegramError, Unit> =
        client.request(ProcessChatJoinRequests(chatId = chatId, inviteLink = inviteLink, approve = approve)).map {
            store.dispatch(InviteLinksAction.JoinRequestsProcessed(chatId, inviteLink))
        }

    private companion object {
        const val PAGE = 50
    }
}
