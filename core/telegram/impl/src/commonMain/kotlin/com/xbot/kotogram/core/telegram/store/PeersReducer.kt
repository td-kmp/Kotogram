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

internal fun AccountState.reducePeers(action: Any): AccountState {
    val reduced = peers.reduce(action)
    return if (reduced === peers) this else copy(peers = reduced)
}

private fun PeersState.reduce(action: Any): PeersState = when (action) {
    is UpdateUser -> action.let { copy(users = users.putting(it.user.id, it.user)) }

    is UpdateUserStatus -> action.let { update ->
        users[update.userId]?.let { user ->
            copy(users = users.putting(user.id, user.copy(status = update.status)))
        } ?: this
    }

    is UpdateBasicGroup -> action.let { update ->
        copy(
            basicGroups = basicGroups.putting(update.basicGroup.id, update.basicGroup),
        )
    }

    is UpdateSupergroup -> action.let { update ->
        copy(
            supergroups = supergroups.putting(update.supergroup.id, update.supergroup),
        )
    }

    is UpdateSecretChat -> action.let { update ->
        copy(
            secretChats = secretChats.putting(update.secretChat.id, update.secretChat),
        )
    }

    is UpdateUserFullInfo -> action.let { update ->
        copy(
            userFullInfos = userFullInfos.putting(update.userId, update.userFullInfo),
        )
    }

    is UpdateBasicGroupFullInfo -> action.let { update ->
        copy(
            basicGroupFullInfos = basicGroupFullInfos.putting(update.basicGroupId, update.basicGroupFullInfo),
        )
    }

    is UpdateSupergroupFullInfo -> action.let { update ->
        copy(
            supergroupFullInfos = supergroupFullInfos.putting(update.supergroupId, update.supergroupFullInfo),
        )
    }

    else -> this
}
