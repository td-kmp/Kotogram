package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.BasicGroup
import io.xbot.tdlib.api.BasicGroupFullInfo
import io.xbot.tdlib.api.Chat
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
) : StoreState()
