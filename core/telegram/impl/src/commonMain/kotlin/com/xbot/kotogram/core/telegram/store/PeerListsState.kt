package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.PagedList
import io.xbot.tdlib.api.BlockList
import io.xbot.tdlib.api.ChatEvent
import io.xbot.tdlib.api.ChatInviteLink
import io.xbot.tdlib.api.ChatInviteLinkMember
import io.xbot.tdlib.api.ChatJoinRequest
import io.xbot.tdlib.api.ChatMember
import io.xbot.tdlib.api.ChatPhoto
import io.xbot.tdlib.api.MessageSender
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

internal class PeerListsState(
    val blockedMessageSenders: PersistentMap<BlockList, PagedList<MessageSender>> = persistentMapOf(),
    val supergroupMembers: PersistentMap<SupergroupMembersKey, PagedList<ChatMember>> = persistentMapOf(),
    val chatInviteLinks: PersistentMap<ChatInviteLinksKey, PagedList<ChatInviteLink>> = persistentMapOf(),
    val chatInviteLinkMembers: PersistentMap<ChatInviteLinkMembersKey, PagedList<ChatInviteLinkMember>> =
        persistentMapOf(),
    val chatJoinRequests: PersistentMap<ChatJoinRequestsKey, PagedList<ChatJoinRequest>> = persistentMapOf(),
    val chatEventLogs: PersistentMap<ChatEventLogKey, PagedList<ChatEvent>> = persistentMapOf(),
    val groupsInCommon: PersistentMap<Long, PagedList<Long>> = persistentMapOf(),
    val userProfilePhotos: PersistentMap<Long, PagedList<ChatPhoto>> = persistentMapOf(),
) {
    fun copy(
        blockedMessageSenders: PersistentMap<BlockList, PagedList<MessageSender>> = this.blockedMessageSenders,
        supergroupMembers: PersistentMap<SupergroupMembersKey, PagedList<ChatMember>> = this.supergroupMembers,
        chatInviteLinks: PersistentMap<ChatInviteLinksKey, PagedList<ChatInviteLink>> = this.chatInviteLinks,
        chatInviteLinkMembers: PersistentMap<ChatInviteLinkMembersKey, PagedList<ChatInviteLinkMember>> =
            this.chatInviteLinkMembers,
        chatJoinRequests: PersistentMap<ChatJoinRequestsKey, PagedList<ChatJoinRequest>> = this.chatJoinRequests,
        chatEventLogs: PersistentMap<ChatEventLogKey, PagedList<ChatEvent>> = this.chatEventLogs,
        groupsInCommon: PersistentMap<Long, PagedList<Long>> = this.groupsInCommon,
        userProfilePhotos: PersistentMap<Long, PagedList<ChatPhoto>> = this.userProfilePhotos,
    ) = PeerListsState(
        blockedMessageSenders,
        supergroupMembers,
        chatInviteLinks,
        chatInviteLinkMembers,
        chatJoinRequests,
        chatEventLogs,
        groupsInCommon,
        userProfilePhotos,
    )
}
