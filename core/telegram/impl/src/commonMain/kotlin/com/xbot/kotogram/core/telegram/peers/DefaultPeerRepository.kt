package com.xbot.kotogram.core.telegram.peers

import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountState
import com.xbot.kotogram.core.telegram.store.AccountStore
import io.xbot.tdlib.api.BasicGroup
import io.xbot.tdlib.api.Chat
import io.xbot.tdlib.api.GetBasicGroup
import io.xbot.tdlib.api.GetChat
import io.xbot.tdlib.api.GetSupergroup
import io.xbot.tdlib.api.GetUser
import io.xbot.tdlib.api.Supergroup
import io.xbot.tdlib.api.User
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

// Adapted from TelegramCore's EngineData peer items, read from the account's store.
internal class DefaultPeerRepository(
    private val store: AccountStore,
    private val client: TdClient,
) : PeerRepository {
    override fun chat(chatId: Long): Flow<Chat?> =
        peer({ it.peers.chats[chatId] }) { client.request(GetChat(chatId = chatId)) }

    override fun user(userId: Long): Flow<User?> =
        peer({ it.peers.users[userId] }) { client.request(GetUser(userId = userId)) }

    override fun basicGroup(basicGroupId: Long): Flow<BasicGroup?> =
        peer({ it.peers.basicGroups[basicGroupId] }) { client.request(GetBasicGroup(basicGroupId = basicGroupId)) }

    override fun supergroup(supergroupId: Long): Flow<Supergroup?> =
        peer({ it.peers.supergroups[supergroupId] }) { client.request(GetSupergroup(supergroupId = supergroupId)) }

    private fun <T : Any> peer(
        read: (AccountState) -> T?,
        ask: suspend () -> Unit,
    ): Flow<T?> = flow {
        // Workaround: a restored back stack can name a peer TDLib hasn't told this instance about yet.
        if (read(store.state.value) == null) ask()
        emitAll(store.state.map(read).distinctUntilChanged { old, new -> old === new })
    }
}
