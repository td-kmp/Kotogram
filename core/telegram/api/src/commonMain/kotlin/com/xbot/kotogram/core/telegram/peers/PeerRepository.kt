package com.xbot.kotogram.core.telegram.peers

import com.xbot.kotogram.core.telegram.Loadable
import io.xbot.tdlib.api.BasicGroup
import io.xbot.tdlib.api.BasicGroupFullInfo
import io.xbot.tdlib.api.Chat
import io.xbot.tdlib.api.Supergroup
import io.xbot.tdlib.api.SupergroupFullInfo
import io.xbot.tdlib.api.User
import io.xbot.tdlib.api.UserFullInfo
import kotlinx.coroutines.flow.Flow

interface PeerRepository {
    fun chat(chatId: Long): Flow<Loadable<Chat>>

    fun user(userId: Long): Flow<Loadable<User>>

    fun basicGroup(basicGroupId: Long): Flow<Loadable<BasicGroup>>

    fun supergroup(supergroupId: Long): Flow<Loadable<Supergroup>>

    fun userFullInfo(userId: Long): Flow<Loadable<UserFullInfo>>

    fun basicGroupFullInfo(basicGroupId: Long): Flow<Loadable<BasicGroupFullInfo>>

    fun supergroupFullInfo(supergroupId: Long): Flow<Loadable<SupergroupFullInfo>>
}
