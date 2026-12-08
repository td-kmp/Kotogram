package com.xbot.kotogram.core.telegram.messages

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import com.xbot.kotogram.core.telegram.account.values
import io.xbot.tdlib.api.Chats
import io.xbot.tdlib.api.GetGroupsInCommon
import io.xbot.tdlib.api.SearchRecentlyFoundChats
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultChatSearchRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-chat-search").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun recentlyFoundChatsTakeThisAccountsChanges() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        tdLib.results[SearchRecentlyFoundChats(query = "", limit = 30)] = Chats(totalCount = 2, chatIds = [3, 4])
        val search = account.test.chatSearchRepository

        watching(search.recentlyFoundChats().values()) { recent ->
            recent.first { it == listOf(3L, 4L) }
            search.addRecentlyFoundChat(4)
            recent.first { it == listOf(4L, 3L) }
            search.clearRecentlyFoundChats()

            recent.first { it == emptyList<Long>() }
        }
    }

    @Test
    fun groupsInCommonPageAfterTheLastChat() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        tdLib.results[GetGroupsInCommon(userId = 7, limit = 30)] = Chats(totalCount = 3, chatIds = [10, 11])
        tdLib.results[GetGroupsInCommon(userId = 7, offsetChatId = 11, limit = 30)] =
            Chats(totalCount = 3, chatIds = [12])
        val search = account.test.chatSearchRepository

        val groups = search.groupsInCommonContext(7).viewed()
        groups.state.first { it.items == [10L, 11L] }
        groups.loadMore()

        groups.state.first { it.items == [10L, 11L, 12L] }
        groups.close()
    }
}
