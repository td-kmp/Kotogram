package com.xbot.kotogram.core.telegram.messages

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.TelegramTestRuntime
import com.xbot.kotogram.core.telegram.account.runTelegram
import io.xbot.tdlib.api.ChatFolderIcon
import io.xbot.tdlib.api.ChatFolderInfo
import io.xbot.tdlib.api.ChatFolderName
import io.xbot.tdlib.api.ChatList
import io.xbot.tdlib.api.ChatListArchive
import io.xbot.tdlib.api.ChatListFolder
import io.xbot.tdlib.api.ChatListMain
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.LoadChats
import io.xbot.tdlib.api.UpdateChatFolders
import io.xbot.tdlib.api.UpdateUnreadChatCount
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class ChatListFillTest {
    private val root = Files.createTempDirectory("kotogram-chat-list-fill").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun everyListTdlibHasntCountedIsLoadedToItsEnd() = runTelegram(tdLib, root) {
        tdLib.chatListPages[ChatListMain] = 2
        val client = clientOf(signIn(userId = 1).id)
        tdLib.sendUpdate(client, folders(5))

        awaitCondition { loadsOf(client, ChatListFolder(chatFolderId = 5)) == 1 }

        assertEquals(3, loadsOf(client, ChatListMain))
        assertEquals(1, loadsOf(client, ChatListArchive))
    }

    @Test
    fun aListTdlibHasCountedIsLeftAlone() = runTelegram(tdLib, root) {
        val auth = awaitAuth()
        val client = clientOf(auth.id)
        tdLib.sendUpdate(client, counted(ChatListMain))
        tdLib.sendUpdate(client, counted(ChatListArchive))
        signIn(userId = 1)
        tdLib.sendUpdate(client, folders(5))

        awaitCondition { loadsOf(client, ChatListFolder(chatFolderId = 5)) == 1 }

        assertEquals(0, loadsOf(client, ChatListMain))
        assertEquals(0, loadsOf(client, ChatListArchive))
    }

    private fun TelegramTestRuntime.loadsOf(
        client: Int,
        list: ChatList,
    ): Int = tdLib.requestsOf(client).count { it is LoadChats && it.chatList == list }

    private fun folders(vararg ids: Int) = UpdateChatFolders(
        chatFolders = ids.map {
            ChatFolderInfo(
                id = it,
                name = ChatFolderName(text = FormattedText("Folder $it")),
                icon = ChatFolderIcon("Custom"),
            )
        },
        mainChatListPosition = 0,
        areTagsEnabled = false,
    )

    private fun counted(list: ChatList) =
        UpdateUnreadChatCount(chatList = list, totalCount = 0, unreadCount = 0, unreadUnmutedCount = 0)
}
