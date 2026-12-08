package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.BasicGroup
import io.xbot.tdlib.api.BasicGroupFullInfo
import io.xbot.tdlib.api.BlockList
import io.xbot.tdlib.api.Chat
import io.xbot.tdlib.api.ChatEvent
import io.xbot.tdlib.api.ChatEvents
import io.xbot.tdlib.api.ChatInviteLink
import io.xbot.tdlib.api.ChatInviteLinkMember
import io.xbot.tdlib.api.ChatInviteLinkMembers
import io.xbot.tdlib.api.ChatInviteLinks
import io.xbot.tdlib.api.ChatJoinRequest
import io.xbot.tdlib.api.ChatJoinRequests
import io.xbot.tdlib.api.ChatMember
import io.xbot.tdlib.api.ChatMembers
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.MessageSenders
import io.xbot.tdlib.api.SecretChat
import io.xbot.tdlib.api.Supergroup
import io.xbot.tdlib.api.SupergroupFullInfo
import io.xbot.tdlib.api.User
import io.xbot.tdlib.api.UserFullInfo
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

internal data class PeersState(
    val chats: PersistentMap<Long, Chat> = persistentMapOf(),
    val users: PersistentMap<Long, User> = persistentMapOf(),
    val basicGroups: PersistentMap<Long, BasicGroup> = persistentMapOf(),
    val supergroups: PersistentMap<Long, Supergroup> = persistentMapOf(),
    val secretChats: PersistentMap<Int, SecretChat> = persistentMapOf(),
    val userFullInfos: PersistentMap<Long, UserFullInfo> = persistentMapOf(),
    val basicGroupFullInfos: PersistentMap<Long, BasicGroupFullInfo> = persistentMapOf(),
    val supergroupFullInfos: PersistentMap<Long, SupergroupFullInfo> = persistentMapOf(),
    val chatEventLogs: PersistentMap<ChatEventLogKey, ListSlot<ChatEvent, ChatEvents>> = persistentMapOf(),
    val supergroupMembers: PersistentMap<SupergroupMembersKey, ListSlot<ChatMember, ChatMembers>> = persistentMapOf(),
    val inviteLinks: PersistentMap<InviteLinksKey, ListSlot<ChatInviteLink, ChatInviteLinks>> = persistentMapOf(),
    val inviteLinkMembers: PersistentMap<InviteLinkMembersKey, ListSlot<ChatInviteLinkMember, ChatInviteLinkMembers>> =
        persistentMapOf(),
    val joinRequests: PersistentMap<JoinRequestsKey, ListSlot<ChatJoinRequest, ChatJoinRequests>> = persistentMapOf(),
    val blockedSenders: PersistentMap<BlockList, ListSlot<MessageSender, MessageSenders>> = persistentMapOf(),
) : StoreState()
