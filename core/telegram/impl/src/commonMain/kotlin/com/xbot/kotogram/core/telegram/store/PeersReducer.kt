package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateBasicGroup
import io.xbot.tdlib.api.UpdateSecretChat
import io.xbot.tdlib.api.UpdateSupergroup
import io.xbot.tdlib.api.UpdateUser
import io.xbot.tdlib.api.UpdateUserStatus

internal object PeersReducer {
    fun reduce(
        state: AccountState,
        update: Update,
    ): AccountState {
        val peers = state.peers
        return when (update) {
            is UpdateUser -> state.copy(peers = peers.copy(users = peers.users.putting(update.user.id, update.user)))

            is UpdateUserStatus -> {
                val user = peers.users[update.userId] ?: return state
                state.copy(peers = peers.copy(users = peers.users.putting(user.id, user.copy(status = update.status))))
            }

            is UpdateBasicGroup -> state.copy(
                peers = peers.copy(basicGroups = peers.basicGroups.putting(update.basicGroup.id, update.basicGroup)),
            )

            is UpdateSupergroup -> state.copy(
                peers = peers.copy(supergroups = peers.supergroups.putting(update.supergroup.id, update.supergroup)),
            )

            is UpdateSecretChat -> state.copy(
                peers = peers.copy(secretChats = peers.secretChats.putting(update.secretChat.id, update.secretChat)),
            )

            else -> state
        }
    }
}
