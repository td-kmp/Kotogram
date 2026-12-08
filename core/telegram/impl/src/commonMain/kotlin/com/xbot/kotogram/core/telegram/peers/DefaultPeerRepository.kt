package com.xbot.kotogram.core.telegram.peers

import com.xbot.kotogram.core.telegram.Loadable
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.cached
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountState
import com.xbot.kotogram.core.telegram.store.AccountStore
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.BasicGroup
import io.xbot.tdlib.api.BasicGroupFullInfo
import io.xbot.tdlib.api.Chat
import io.xbot.tdlib.api.GetBasicGroup
import io.xbot.tdlib.api.GetBasicGroupFullInfo
import io.xbot.tdlib.api.GetChat
import io.xbot.tdlib.api.GetSupergroup
import io.xbot.tdlib.api.GetSupergroupFullInfo
import io.xbot.tdlib.api.GetUser
import io.xbot.tdlib.api.GetUserFullInfo
import io.xbot.tdlib.api.Supergroup
import io.xbot.tdlib.api.SupergroupFullInfo
import io.xbot.tdlib.api.User
import io.xbot.tdlib.api.UserFullInfo
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

// Adapted from TelegramCore's EngineData peer items, read from the account's store.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultPeerRepository(
    private val store: AccountStore,
    private val client: TdClient,
) : PeerRepository {
    override fun chat(chatId: Long): Flow<Loadable<Chat>> = store.cached(
        read = { it.peers.chats[chatId] },
        ask = { client.request(GetChat(chatId = chatId)) },
    )

    override fun user(userId: Long): Flow<Loadable<User>> = store.cached(
        read = { it.peers.users[userId] },
        ask = { client.request(GetUser(userId = userId)) },
    )

    override fun basicGroup(basicGroupId: Long): Flow<Loadable<BasicGroup>> = store.cached(
        read = { it.peers.basicGroups[basicGroupId] },
        ask = { client.request(GetBasicGroup(basicGroupId = basicGroupId)) },
    )

    override fun supergroup(supergroupId: Long): Flow<Loadable<Supergroup>> = store.cached(
        read = { it.peers.supergroups[supergroupId] },
        ask = { client.request(GetSupergroup(supergroupId = supergroupId)) },
    )

    // Workaround: TDLib sends a full info only once asked, and a restored back stack can name an unsent peer.
    override fun userFullInfo(userId: Long): Flow<Loadable<UserFullInfo>> = store.cached(
        read = { it.peers.userFullInfos[userId] },
        ask = { client.request(GetUserFullInfo(userId = userId)) },
    )

    override fun basicGroupFullInfo(basicGroupId: Long): Flow<Loadable<BasicGroupFullInfo>> = store.cached(
        read = { it.peers.basicGroupFullInfos[basicGroupId] },
        ask = { client.request(GetBasicGroupFullInfo(basicGroupId = basicGroupId)) },
    )

    override fun supergroupFullInfo(supergroupId: Long): Flow<Loadable<SupergroupFullInfo>> = store.cached(
        read = { it.peers.supergroupFullInfos[supergroupId] },
        ask = { client.request(GetSupergroupFullInfo(supergroupId = supergroupId)) },
    )
}
