package com.xbot.kotogram.core.telegram.privacy

import com.xbot.kotogram.core.telegram.PagedList
import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.chat
import io.xbot.tdlib.api.BlockListMain
import io.xbot.tdlib.api.ChatTypePrivate
import io.xbot.tdlib.api.GetBlockedMessageSenders
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.MessageSenderChat
import io.xbot.tdlib.api.MessageSenderUser
import io.xbot.tdlib.api.MessageSenders
import io.xbot.tdlib.api.UpdateChatBlockList
import io.xbot.tdlib.api.UpdateNewChat
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultBlockedPeersRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-blocked").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun theViewLoadsTheFirstPageAndMoreComeOnDemand() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        tdLib.results[GetBlockedMessageSenders(BlockListMain, offset = 0, limit = 50)] =
            MessageSenders(totalCount = 3, senders = [user(2), user(3)])
        tdLib.results[GetBlockedMessageSenders(BlockListMain, offset = 2, limit = 50)] =
            MessageSenders(totalCount = 3, senders = [MessageSenderChat(chatId = -100)])
        val blocked = account.koinScope.get<BlockedPeersRepository>()

        watching(blocked.blockedMessageSenders(BlockListMain)) { list ->
            val first = list.filterNotNull().first { it.isLoaded }
            assertEquals(PagedList([user(2), user(3)], totalCount = 3, isLoaded = true, canLoadMore = true), first)
            blocked.loadMoreBlockedMessageSenders(BlockListMain)

            val all = list.filterNotNull().first { it.items.size == 3 }
            assertEquals(false, all.canLoadMore)
        }
    }

    @Test
    fun aListStaysWhileViewedAndGoesWithItsLastViewer() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        tdLib.results[GetBlockedMessageSenders(BlockListMain, offset = 0, limit = 50)] =
            MessageSenders(totalCount = 2, senders = [user(2), user(3)])
        val blocked = account.koinScope.get<BlockedPeersRepository>()
        val store = account.koinScope.get<AccountStore>()
        val view = blocked.blockedMessageSenders(BlockListMain)

        watching(view) { outer ->
            outer.filterNotNull().first { it.isLoaded }
            watching(view) { inner -> inner.filterNotNull().first { it.isLoaded } }

            assertEquals(true, store.state.value.peerLists.blockedMessageSenders[BlockListMain]?.isLoaded)
        }

        assertEquals(null, store.state.value.peerLists.blockedMessageSenders[BlockListMain])
    }

    @Test
    fun blockingElsewhereAndHereChangesTheList() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.results[GetBlockedMessageSenders(BlockListMain, offset = 0, limit = 50)] =
            MessageSenders(totalCount = 1, senders = [user(2)])
        tdLib.sendUpdate(
            client,
            UpdateNewChat(chat(2).copy(type = ChatTypePrivate(userId = 2), blockList = BlockListMain)),
        )
        tdLib.sendUpdate(client, UpdateNewChat(chat(4).copy(type = ChatTypePrivate(userId = 4))))
        val blocked = account.koinScope.get<BlockedPeersRepository>()

        watching(blocked.blockedMessageSenders(BlockListMain)) { list ->
            list.filterNotNull().first { it.isLoaded }
            tdLib.sendUpdate(client, UpdateChatBlockList(chatId = 4, blockList = BlockListMain))
            list.filterNotNull().first { it.items == listOf(user(4), user(2)) }
            tdLib.sendUpdate(client, UpdateChatBlockList(chatId = 2, blockList = null))
            list.filterNotNull().first { it.items == listOf(user(4)) }
            blocked.setMessageSenderBlockList(user(5), BlockListMain)

            assertEquals(2, list.filterNotNull().first { it.items == listOf(user(5), user(4)) }.totalCount)
        }
    }

    @Test
    fun theCountFollowsChangesPastTheLoadedPages() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.results[GetBlockedMessageSenders(BlockListMain, offset = 0, limit = 50)] =
            MessageSenders(totalCount = 5, senders = [user(2), user(3)])
        val blockedChat = chat(9).copy(type = ChatTypePrivate(userId = 9), blockList = BlockListMain)
        tdLib.sendUpdate(client, UpdateNewChat(blockedChat))
        tdLib.sendUpdate(client, UpdateNewChat(chat(8).copy(type = ChatTypePrivate(userId = 8))))
        val blocked = account.koinScope.get<BlockedPeersRepository>()

        watching(blocked.blockedMessageSenders(BlockListMain)) { list ->
            list.filterNotNull().first { it.isLoaded }
            tdLib.sendUpdate(client, UpdateChatBlockList(chatId = 9, blockList = null))
            list.filterNotNull().first { it.totalCount == 4 && it.items == listOf(user(2), user(3)) }
            tdLib.sendUpdate(client, UpdateChatBlockList(chatId = 8, blockList = BlockListMain))

            list.filterNotNull().first { it.totalCount == 5 && it.items == listOf(user(8), user(2), user(3)) }
        }
    }

    private fun user(userId: Long): MessageSender = MessageSenderUser(userId = userId)
}
