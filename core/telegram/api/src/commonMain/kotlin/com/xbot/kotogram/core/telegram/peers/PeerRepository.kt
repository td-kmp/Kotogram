package com.xbot.kotogram.core.telegram.peers

import io.xbot.tdlib.api.BasicGroup
import io.xbot.tdlib.api.BasicGroupFullInfo
import io.xbot.tdlib.api.Chat
import io.xbot.tdlib.api.Supergroup
import io.xbot.tdlib.api.SupergroupFullInfo
import io.xbot.tdlib.api.User
import io.xbot.tdlib.api.UserFullInfo
import kotlinx.coroutines.flow.Flow

interface PeerRepository {
    fun chat(chatId: Long): Flow<Chat?>

    fun user(userId: Long): Flow<User?>

    fun basicGroup(basicGroupId: Long): Flow<BasicGroup?>

    fun supergroup(supergroupId: Long): Flow<Supergroup?>

    fun userFullInfo(userId: Long): Flow<UserFullInfo?>

    fun basicGroupFullInfo(basicGroupId: Long): Flow<BasicGroupFullInfo?>

    fun supergroupFullInfo(supergroupId: Long): Flow<SupergroupFullInfo?>
}
