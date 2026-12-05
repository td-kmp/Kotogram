package com.xbot.kotogram.core.telegram.peers

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.store.chat
import io.xbot.tdlib.api.GetChat
import io.xbot.tdlib.api.UpdateChatTitle
import io.xbot.tdlib.api.UpdateNewChat
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DefaultPeerRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-peers").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun aChatFollowsItsUpdates() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.sendUpdate(client, UpdateNewChat(chat(3)))
        val chats = account.koinScope.get<PeerRepository>().chat(3)
        chats.first { it != null }

        tdLib.sendUpdate(client, UpdateChatTitle(chatId = 3, title = "Renamed"))

        assertEquals("Renamed", chats.first { it?.title == "Renamed" }?.title)
    }

    @Test
    fun anUnknownChatIsAskedFromTdlib() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)

        account.koinScope.get<PeerRepository>().chat(42).first()

        assertTrue(tdLib.requestsOf(client).any { it is GetChat && it.chatId == 42L })
    }
}
