package com.xbot.kotogram.core.telegram.peers

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import com.xbot.kotogram.core.telegram.account.values
import com.xbot.kotogram.core.telegram.messages.ChatSearchRepository
import io.xbot.tdlib.api.Chats
import io.xbot.tdlib.api.Count
import io.xbot.tdlib.api.GetChatSimilarChatCount
import io.xbot.tdlib.api.GetChatSimilarChats
import io.xbot.tdlib.api.SetChatMessageAutoDeleteTime
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DefaultChatSettingsRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-chat-settings").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun theAutoDeleteTimerGoesToTdlib() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)

        account.test.chatSettingsRepository.setChatMessageAutoDeleteTime(CHAT, messageAutoDeleteTime = DAY)

        assertTrue(SetChatMessageAutoDeleteTime(CHAT, DAY) in tdLib.requestsOf(clientOf(account.id)))
    }

    @Test
    fun similarChatsComeAsIdsAndACount() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        tdLib.results[GetChatSimilarChats(chatId = CHAT)] = Chats(totalCount = 2, chatIds = [7, 8])
        tdLib.results[GetChatSimilarChatCount(chatId = CHAT, returnLocal = true)] = Count(count = 2)
        val search = account.test.chatSearchRepository

        assertEquals(listOf(7L, 8L), search.chatSimilarChats(CHAT).values().first { it?.isComplete == true }?.items)
        assertEquals(2, search.getChatSimilarChatCount(CHAT, returnLocal = true).getOrNull())
    }

    private companion object {
        const val CHAT = 5L
        const val DAY = 86_400
    }
}
