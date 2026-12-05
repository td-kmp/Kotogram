package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.BasicGroup
import io.xbot.tdlib.api.Chat
import io.xbot.tdlib.api.SecretChat
import io.xbot.tdlib.api.Supergroup
import io.xbot.tdlib.api.User
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

internal class PeersState(
    val chats: PersistentMap<Long, Chat> = persistentMapOf(),
    val users: PersistentMap<Long, User> = persistentMapOf(),
    val basicGroups: PersistentMap<Long, BasicGroup> = persistentMapOf(),
    val supergroups: PersistentMap<Long, Supergroup> = persistentMapOf(),
    val secretChats: PersistentMap<Int, SecretChat> = persistentMapOf(),
) {
    fun copy(
        chats: PersistentMap<Long, Chat> = this.chats,
        users: PersistentMap<Long, User> = this.users,
        basicGroups: PersistentMap<Long, BasicGroup> = this.basicGroups,
        supergroups: PersistentMap<Long, Supergroup> = this.supergroups,
        secretChats: PersistentMap<Int, SecretChat> = this.secretChats,
    ) = PeersState(chats, users, basicGroups, supergroups, secretChats)
}
