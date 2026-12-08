package com.xbot.kotogram.core.telegram.peers

import com.xbot.kotogram.core.telegram.Loadable
import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import com.xbot.kotogram.core.telegram.account.values
import com.xbot.kotogram.core.telegram.store.chat
import io.xbot.tdlib.api.AcceptedGiftTypes
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.GetChat
import io.xbot.tdlib.api.GetUserFullInfo
import io.xbot.tdlib.api.GiftSettings
import io.xbot.tdlib.api.UpdateChatTitle
import io.xbot.tdlib.api.UpdateNewChat
import io.xbot.tdlib.api.UpdateUserFullInfo
import io.xbot.tdlib.api.UserFullInfo
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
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
        val chats = account.test.peerRepository.chat(3).values()
        chats.first { it != null }

        tdLib.sendUpdate(client, UpdateChatTitle(chatId = 3, title = "Renamed"))

        assertEquals("Renamed", chats.first { it?.title == "Renamed" }?.title)
    }

    @Test
    fun anUnknownChatIsAskedFromTdlib() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)

        account.test.peerRepository.chat(42).first { it !is Loadable.Loading }

        assertTrue(tdLib.requestsOf(client).any { it is GetChat && it.chatId == 42L })
    }

    @Test
    fun aFullInfoIsAskedOnceThenFollowsTdlib() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.results[GetUserFullInfo(userId = 7)] = fullInfo("asked")
        val peers = account.test.peerRepository
        val bios = MutableStateFlow<String?>(null)

        coroutineScope {
            val job = launch { peers.userFullInfo(7).values().collect { bios.value = it?.bio?.text } }
            awaitCondition { GetUserFullInfo(userId = 7) in tdLib.requestsOf(client) }
            tdLib.sendUpdate(client, UpdateUserFullInfo(userId = 7, userFullInfo = fullInfo("first")))
            bios.first { it == "first" }
            tdLib.sendUpdate(client, UpdateUserFullInfo(userId = 7, userFullInfo = fullInfo("changed")))
            bios.first { it == "changed" }
            job.cancel()
        }
        peers.userFullInfo(7).values().first()

        assertEquals(1, tdLib.requestsOf(client).count { it == GetUserFullInfo(userId = 7) })
    }

    private fun fullInfo(bio: String) = UserFullInfo(
        bio = FormattedText(text = bio),
        giftSettings = GiftSettings(acceptedGiftTypes = AcceptedGiftTypes()),
    )
}
