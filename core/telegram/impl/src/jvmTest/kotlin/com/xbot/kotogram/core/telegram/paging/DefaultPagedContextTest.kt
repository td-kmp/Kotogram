package com.xbot.kotogram.core.telegram.paging

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import io.xbot.tdlib.api.BlockListMain
import io.xbot.tdlib.api.GetBlockedMessageSenders
import io.xbot.tdlib.api.MessageSenderChat
import io.xbot.tdlib.api.MessageSenderUser
import io.xbot.tdlib.api.MessageSenders
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultPagedContextTest {
    private val root = Files.createTempDirectory("kotogram-paged").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun aViewerArrivingAsTheLastOneLeavesStillGetsTheList() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        tdLib.results[FIRST] = MessageSenders(totalCount = 1, senders = [MessageSenderUser(userId = 2)])
        val context = account.test.blockedPeersRepository.blockedMessageSendersContext(BlockListMain)
        var viewed = context.viewed()
        viewed.state.first { it.items.size == 1 }
        repeat(ROUNDS) {
            val next = context.viewed()
            viewed.close()
            next.state.first { it.items.size == 1 }
            viewed = next
        }
        viewed.close()
        awaitCondition { account.test.accountStore.state.value.peers.blockedSenders.isEmpty() }
    }

    @Test
    fun loadsAtOnceAskForThePageOnce() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.results[FIRST] = MessageSenders(totalCount = 3, senders = [MessageSenderUser(2), MessageSenderUser(3)])
        tdLib.results[SECOND] = MessageSenders(totalCount = 3, senders = [MessageSenderChat(chatId = -100)])
        val blocked = account.test.blockedPeersRepository.blockedMessageSendersContext(BlockListMain).viewed()
        blocked.state.first { it.items.size == 2 }
        coroutineScope { repeat(LOADS) { launch { blocked.loadMore() } } }
        blocked.state.first { it.items.size == 3 && it.isComplete }
        assertEquals(1, tdLib.requestsOf(client).count { it == SECOND })
        blocked.close()
    }

    private companion object {
        const val ROUNDS = 200
        const val LOADS = 16
        val FIRST = GetBlockedMessageSenders(BlockListMain, offset = 0, limit = 50)
        val SECOND = GetBlockedMessageSenders(BlockListMain, offset = 2, limit = 50)
    }
}
