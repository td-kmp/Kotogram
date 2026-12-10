package com.xbot.kotogram.core.telegram.privacy

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds

class DefaultBlockedPeersRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-blocked").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun theFirstPageLoadsAndMoreComeOnDemand() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        tdLib.results[GetBlockedMessageSenders(BlockListMain, offset = 0, limit = 50)] =
            MessageSenders(totalCount = 3, senders = [user(2), user(3)])
        tdLib.results[GetBlockedMessageSenders(BlockListMain, offset = 2, limit = 50)] =
            MessageSenders(totalCount = 3, senders = [MessageSenderChat(chatId = -100)])
        val blocked = account.test.blockedPeersRepository.blockedMessageSendersContext(BlockListMain).viewed()

        blocked.state.first { it.items == [user(2), user(3)] }
        assertEquals(3, blocked.totalCount)
        blocked.loadMore()
        blocked.state.first { it.items == [user(2), user(3), MessageSenderChat(chatId = -100)] }
        blocked.close()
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
        val repository = account.test.blockedPeersRepository
        val blocked = repository.blockedMessageSendersContext(BlockListMain).viewed()

        blocked.state.first { it.items == [user(2)] }
        tdLib.sendUpdate(client, UpdateChatBlockList(chatId = 4, blockList = BlockListMain))
        blocked.state.first { it.items == [user(4), user(2)] }
        tdLib.sendUpdate(client, UpdateChatBlockList(chatId = 2, blockList = null))
        blocked.state.first { it.items == [user(4)] }
        repository.setMessageSenderBlockList(user(5), BlockListMain)
        blocked.state.first { it.items == [user(5), user(4)] }
        assertEquals(2, blocked.totalCount)
        blocked.close()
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
        val blocked = account.test.blockedPeersRepository.blockedMessageSendersContext(BlockListMain).viewed()

        blocked.state.first { it.items == [user(2), user(3)] }
        tdLib.sendUpdate(client, UpdateChatBlockList(chatId = 9, blockList = null))
        blocked.state.first { it.totalCount == 4 }
        tdLib.sendUpdate(client, UpdateChatBlockList(chatId = 8, blockList = BlockListMain))
        blocked.state.first { it.items == [user(8), user(2), user(3)] }
        assertEquals(5, blocked.totalCount)
        blocked.close()
    }

    @Test
    fun aListNobodyViewsIsDropped() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.results[GetBlockedMessageSenders(BlockListMain, offset = 0, limit = 50)] =
            MessageSenders(totalCount = 1, senders = [user(2)])
        tdLib.sendUpdate(client, UpdateNewChat(chat(4).copy(type = ChatTypePrivate(userId = 4))))
        val blocked = account.test.blockedPeersRepository.blockedMessageSendersContext(BlockListMain).viewed()
        blocked.state.first { it.items == [user(2)] }

        blocked.close()
        awaitCondition { account.test.accountStore.state.value.peers.blockedSenders.isEmpty() }
        tdLib.sendUpdate(client, UpdateChatBlockList(chatId = 4, blockList = BlockListMain))

        assertNull(withTimeoutOrNull(1.seconds) { blocked.state.first { it.items.size == 2 } })
    }

    private fun user(userId: Long): MessageSender = MessageSenderUser(userId = userId)
}
