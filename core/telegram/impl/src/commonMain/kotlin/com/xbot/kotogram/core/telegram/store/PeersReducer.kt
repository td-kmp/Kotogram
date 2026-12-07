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

internal val PeersReducer = reducer(AccountState::peers, { copy(peers = it) }) {
    on<UpdateUser> { copy(users = users.putting(it.user.id, it.user)) }

    on<UpdateUserStatus> { update ->
        users[update.userId]?.let { user ->
            copy(users = users.putting(user.id, user.copy(status = update.status)))
        } ?: this
    }

    on<UpdateBasicGroup> { update ->
        copy(
            basicGroups = basicGroups.putting(update.basicGroup.id, update.basicGroup),
        )
    }

    on<UpdateSupergroup> { update ->
        copy(
            supergroups = supergroups.putting(update.supergroup.id, update.supergroup),
        )
    }

    on<UpdateSecretChat> { update ->
        copy(
            secretChats = secretChats.putting(update.secretChat.id, update.secretChat),
        )
    }

    on<UpdateUserFullInfo> { update ->
        copy(
            userFullInfos = userFullInfos.putting(update.userId, update.userFullInfo),
        )
    }

    on<UpdateBasicGroupFullInfo> { update ->
        copy(
            basicGroupFullInfos = basicGroupFullInfos.putting(update.basicGroupId, update.basicGroupFullInfo),
        )
    }

    on<UpdateSupergroupFullInfo> { update ->
        copy(
            supergroupFullInfos = supergroupFullInfos.putting(update.supergroupId, update.supergroupFullInfo),
        )
    }
}
