package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateBasicGroup
import io.xbot.tdlib.api.UpdateBasicGroupFullInfo
import io.xbot.tdlib.api.UpdateSecretChat
import io.xbot.tdlib.api.UpdateSupergroup
import io.xbot.tdlib.api.UpdateSupergroupFullInfo
import io.xbot.tdlib.api.UpdateUser
import io.xbot.tdlib.api.UpdateUserFullInfo
import io.xbot.tdlib.api.UpdateUserStatus

internal object PeersReducer : SliceReducer<PeersState>(
    AccountState::peers,
    { state, peers -> state.copy(peers = peers) },
) {
    override fun reduce(
        slice: PeersState,
        update: Update,
    ): PeersState = when (update) {
        is UpdateUser -> slice.copy(users = slice.users.putting(update.user.id, update.user))

        is UpdateUserStatus -> slice.users[update.userId]?.let { user ->
            slice.copy(users = slice.users.putting(user.id, user.copy(status = update.status)))
        } ?: slice

        is UpdateBasicGroup -> slice.copy(
            basicGroups = slice.basicGroups.putting(update.basicGroup.id, update.basicGroup),
        )

        is UpdateSupergroup -> slice.copy(
            supergroups = slice.supergroups.putting(update.supergroup.id, update.supergroup),
        )

        is UpdateSecretChat -> slice.copy(
            secretChats = slice.secretChats.putting(update.secretChat.id, update.secretChat),
        )

        is UpdateUserFullInfo -> slice.copy(
            userFullInfos = slice.userFullInfos.putting(update.userId, update.userFullInfo),
        )

        is UpdateBasicGroupFullInfo -> slice.copy(
            basicGroupFullInfos = slice.basicGroupFullInfos.putting(update.basicGroupId, update.basicGroupFullInfo),
        )

        is UpdateSupergroupFullInfo -> slice.copy(
            supergroupFullInfos = slice.supergroupFullInfos.putting(update.supergroupId, update.supergroupFullInfo),
        )

        else -> slice
    }
}
