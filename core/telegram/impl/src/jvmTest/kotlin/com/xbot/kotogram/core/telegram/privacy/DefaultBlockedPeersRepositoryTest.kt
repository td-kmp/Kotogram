package com.xbot.kotogram.core.telegram.privacy

import com.xbot.kotogram.core.telegram.PagedList
import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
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
    fun blockingElsewhereAndHereChangesTheList() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.results[GetBlockedMessageSenders(BlockListMain, offset = 0, limit = 50)] =
            MessageSenders(totalCount = 1, senders = [user(2)])
        for (userId in [2L, 4L]) {
            tdLib.sendUpdate(client, UpdateNewChat(chat(userId).copy(type = ChatTypePrivate(userId = userId))))
        }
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

    private fun user(userId: Long): MessageSender = MessageSenderUser(userId = userId)
}
