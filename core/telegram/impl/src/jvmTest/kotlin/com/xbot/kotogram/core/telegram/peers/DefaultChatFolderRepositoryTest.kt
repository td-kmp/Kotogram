package com.xbot.kotogram.core.telegram.peers

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import com.xbot.kotogram.core.telegram.store.AccountClient
import io.xbot.tdlib.api.ChatFolderIcon
import io.xbot.tdlib.api.ChatFolderInfo
import io.xbot.tdlib.api.ChatFolderName
import io.xbot.tdlib.api.ChatListFolder
import io.xbot.tdlib.api.ChatListMain
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.UpdateChatFolders
import io.xbot.tdlib.api.UpdateUnreadChatCount
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultChatFolderRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-chat-folders").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun theFirstValueHasWhatTdlibSentBefore() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        val work = ChatListFolder(chatFolderId = 5)
        val count = UpdateUnreadChatCount(chatList = work, totalCount = 9, unreadCount = 3, unreadUnmutedCount = 1)
        tdLib.sendUpdate(
            client,
            UpdateChatFolders(
                chatFolders = [
                    ChatFolderInfo(
                        id = 5,
                        name = ChatFolderName(FormattedText("Work")),
                        icon = ChatFolderIcon("Work"),
                    ),
                ],
                mainChatListPosition = 1,
                areTagsEnabled = true,
            ),
        )
        tdLib.sendUpdate(client, count)
        val store = account.test.accountStore
        awaitCondition { store.state.value.chatLists.unreadChatCounts[work] != null }

        val folders = account.test.chatFolderRepository.folders.value

        assertEquals([work, ChatListMain], folders?.entries?.map { it.chatList })
        assertEquals(count, folders?.entries?.first()?.unreadChatCount)
        assertEquals(true, folders?.areTagsEnabled)
    }
}
