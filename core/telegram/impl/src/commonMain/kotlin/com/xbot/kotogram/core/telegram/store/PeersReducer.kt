@file:Suppress("TooManyFunctions")

package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.extensions.editing
import com.xbot.kotogram.core.telegram.extensions.editingList
import com.xbot.kotogram.core.telegram.extensions.inserting
import com.xbot.kotogram.core.telegram.extensions.reloading
import com.xbot.kotogram.core.telegram.extensions.removing
import com.xbot.kotogram.core.telegram.extensions.removingLoaded
import com.xbot.kotogram.core.telegram.extensions.removingMember
import com.xbot.kotogram.core.telegram.extensions.replacing
import io.xbot.tdlib.api.BlockList
import io.xbot.tdlib.api.ChatInviteLink
import io.xbot.tdlib.api.ChatInviteLinks
import io.xbot.tdlib.api.ChatJoinRequest
import io.xbot.tdlib.api.ChatJoinRequests
import io.xbot.tdlib.api.ChatMember
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.MessageSenderUser
import io.xbot.tdlib.api.SupergroupMembersFilter
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateBasicGroup
import io.xbot.tdlib.api.UpdateBasicGroupFullInfo
import io.xbot.tdlib.api.UpdateSecretChat
import io.xbot.tdlib.api.UpdateSupergroup
import io.xbot.tdlib.api.UpdateSupergroupFullInfo
import io.xbot.tdlib.api.UpdateUser
import io.xbot.tdlib.api.UpdateUserFullInfo
import io.xbot.tdlib.api.UpdateUserStatus

internal fun AccountState.reducePeers(update: Update): AccountState {
    val reduced = peers.reduce(update)
    return if (reduced === peers) this else copy(peers = reduced)
}

private fun PeersState.reduce(update: Update): PeersState = when (update) {
    is UpdateUser -> update.let { copy(users = users.putting(it.user.id, it.user)) }

    is UpdateUserStatus -> {
        users[update.userId]?.let { user ->
            copy(users = users.putting(user.id, user.copy(status = update.status)))
        } ?: this
    }

    is UpdateBasicGroup -> {
        copy(
            basicGroups = basicGroups.putting(update.basicGroup.id, update.basicGroup),
        )
    }

    is UpdateSupergroup -> {
        copy(
            supergroups = supergroups.putting(update.supergroup.id, update.supergroup),
        )
    }

    is UpdateSecretChat -> {
        copy(
            secretChats = secretChats.putting(update.secretChat.id, update.secretChat),
        )
    }

    is UpdateUserFullInfo -> {
        val known = userFullInfos[update.userId]?.takeIf { update.userId !in chats }
        copy(userFullInfos = userFullInfos.putting(update.userId, update.userFullInfo)).movingBlockedSender(
            sender = known?.let { MessageSenderUser(update.userId) },
            was = known?.blockList,
            now = update.userFullInfo.blockList,
        )
    }

    is UpdateBasicGroupFullInfo -> {
        copy(
            basicGroupFullInfos = basicGroupFullInfos.putting(update.basicGroupId, update.basicGroupFullInfo),
        )
    }

    is UpdateSupergroupFullInfo -> {
        copy(
            supergroupFullInfos = supergroupFullInfos.putting(update.supergroupId, update.supergroupFullInfo),
        )
    }

    else -> this
}

// Adapted from TelegramCore's BlockedPeersContext: a sender joins the top of its new list and leaves its old one.
internal fun PeersState.movingBlockedSender(
    sender: MessageSender?,
    was: BlockList?,
    now: BlockList?,
): PeersState {
    if (sender == null || was == now) return this
    val edited = blockedSenders.editing { blockList, slot ->
        slot.editingList {
            when (blockList) {
                now -> inserting(sender) { it == sender }
                was -> removingMember { it == sender }
                else -> this
            }
        }
    }
    return if (edited === blockedSenders) this else copy(blockedSenders = edited)
}

internal fun PeersState.blockingSender(
    sender: MessageSender,
    now: BlockList?,
): PeersState {
    val edited = blockedSenders.editing { blockList, slot ->
        slot.editingList { if (blockList == now) inserting(sender) { it == sender } else removing { it == sender } }
    }
    return if (edited === blockedSenders) this else copy(blockedSenders = edited)
}

internal inline fun PeersState.changingSupergroupMember(
    supergroupId: Long,
    member: ChatMember,
    takes: (SupergroupMembersFilter?) -> Boolean,
): PeersState {
    val edited = supergroupMembers.editing { key, slot ->
        if (key.supergroupId != supergroupId) {
            slot
        } else {
            slot.editingList {
                val isTaken = takes(key.filter)
                val isSame = { candidate: ChatMember -> candidate.memberId == member.memberId }
                when {
                    items.any(isSame) -> if (isTaken) replacing(isSame) { member } else removing(isSame)
                    isTaken -> inserting(member, isSame)
                    else -> this
                }
            }
        }
    }
    return if (edited === supergroupMembers) this else copy(supergroupMembers = edited)
}

internal fun PeersState.changingInviteLinks(
    chatId: Long,
    links: List<ChatInviteLink>,
): PeersState = editingInviteLinks { key, slot ->
    if (key.chatId != chatId) {
        slot
    } else {
        slot.editingList {
            links.filter { it.creatorUserId == key.creatorUserId }.fold(this) { list, link ->
                val isSame = { candidate: ChatInviteLink -> candidate.inviteLink == link.inviteLink }
                when {
                    link.isRevoked != key.isRevoked -> list.removingLoaded(isSame)
                    list.items.any(isSame) -> list.replacing(isSame) { link }
                    else -> list.inserting(link, isSame)
                }
            }
        }
    }
}

internal fun PeersState.reloadingInviteLinks(chatId: Long): PeersState =
    editingInviteLinks { key, slot -> if (key.chatId == chatId) slot.reloading() else slot }

internal fun PeersState.withoutRevokedInviteLink(
    chatId: Long,
    inviteLink: String,
): PeersState = editingInviteLinks { key, slot ->
    if (key.chatId == chatId &&
        key.isRevoked
    ) slot.editingList { removingLoaded { it.inviteLink == inviteLink } } else slot
}

internal fun PeersState.withoutJoinRequest(
    chatId: Long,
    userId: Long,
): PeersState = editingJoinRequests { key, slot ->
    when {
        key.chatId != chatId -> slot
        key.inviteLink.isEmpty() && key.query.isEmpty() -> slot.editingList { removingMember { it.userId == userId } }
        else -> slot.editingList { removingLoaded { it.userId == userId } }
    }
}

internal fun PeersState.reloadingJoinRequests(
    chatId: Long,
    inviteLink: String,
): PeersState = editingJoinRequests { key, slot ->
    val isThisList = inviteLink.isEmpty() || inviteLink == key.inviteLink || key.inviteLink.isEmpty()
    if (key.chatId == chatId && isThisList) slot.reloading() else slot
}

private inline fun PeersState.editingInviteLinks(
    edit: (InviteLinksKey, ListSlot<ChatInviteLink, ChatInviteLinks>) -> ListSlot<ChatInviteLink, ChatInviteLinks>,
): PeersState {
    val edited = inviteLinks.editing(edit)
    return if (edited === inviteLinks) this else copy(inviteLinks = edited)
}

private inline fun PeersState.editingJoinRequests(
    edit: (JoinRequestsKey, ListSlot<ChatJoinRequest, ChatJoinRequests>) -> ListSlot<ChatJoinRequest, ChatJoinRequests>,
): PeersState {
    val edited = joinRequests.editing(edit)
    return if (edited === joinRequests) this else copy(joinRequests = edited)
}
