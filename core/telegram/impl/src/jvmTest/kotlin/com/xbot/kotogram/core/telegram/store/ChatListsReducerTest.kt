package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.ChatFolderIcon
import io.xbot.tdlib.api.ChatFolderInfo
import io.xbot.tdlib.api.ChatFolderName
import io.xbot.tdlib.api.ChatListArchive
import io.xbot.tdlib.api.ChatListMain
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.UpdateChatFolders
import io.xbot.tdlib.api.UpdateChatLastMessage
import io.xbot.tdlib.api.UpdateChatPosition
import io.xbot.tdlib.api.UpdateNewChat
import io.xbot.tdlib.api.UpdateUnreadChatCount
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class ChatListsReducerTest {
    @Test
    fun aNewChatTakesItsPlaceInEveryListItIsIn() {
        val state = AccountState().reduced(
            UpdateNewChat(chat(1, positions = [position(ChatListMain, 10), position(ChatListArchive, 5)])),
            UpdateNewChat(chat(2, positions = [position(ChatListMain, 20)])),
        )
        assertEquals([2L, 1L], state.chatLists.orders[ChatListMain]?.chatIds)
        assertEquals([1L], state.chatLists.orders[ChatListArchive]?.chatIds)
    }

    @Test
    fun anOrderOfZeroTakesTheChatOutOfTheList() {
        val state = AccountState().reduced(
            UpdateNewChat(chat(1, positions = [position(ChatListMain, 10)])),
            UpdateChatPosition(chatId = 1, position = position(ChatListMain, 0)),
        )
        assertEquals([], state.chatLists.orders[ChatListMain]?.chatIds)
        assertEquals([], state.peers.chats[1]?.positions)
    }

    @Test
    fun aLastMessageWithoutAListTakesTheChatOutOfIt() {
        val state = AccountState().reduced(
            UpdateNewChat(chat(1, positions = [position(ChatListMain, 10), position(ChatListArchive, 5)])),
            UpdateChatLastMessage(
                chatId = 1,
                lastMessage = message(1, chatId = 1),
                positions = [position(ChatListMain, 30)],
            ),
        )
        assertEquals([1L], state.chatLists.orders[ChatListMain]?.chatIds)
        assertEquals([], state.chatLists.orders[ChatListArchive]?.chatIds)
    }

    @Test
    fun chatsOfTheSameOrderGoByIdDescending() {
        val state = AccountState().reduced(
            UpdateNewChat(chat(1, positions = [position(ChatListMain, 10)])),
            UpdateNewChat(chat(3, positions = [position(ChatListMain, 10)])),
            UpdateNewChat(chat(2, positions = [position(ChatListMain, 10)])),
        )
        assertEquals([3L, 2L, 1L], state.chatLists.orders[ChatListMain]?.chatIds)
    }

    @Test
    fun foldersAndCountsAreTdlibsOwn() {
        val folders = UpdateChatFolders(
            chatFolders = [
                ChatFolderInfo(
                    id = 1,
                    name = ChatFolderName(text = FormattedText("Work")),
                    icon = ChatFolderIcon("Work"),
                ),
            ],
            mainChatListPosition = 0,
            areTagsEnabled = false,
        )
        val count =
            UpdateUnreadChatCount(chatList = ChatListMain, totalCount = 9, unreadCount = 2, unreadUnmutedCount = 1)
        val state = AccountState().reduced(folders, count)
        assertSame(folders, state.chatLists.folders)
        assertSame(count, state.chatLists.unreadChatCounts[ChatListMain])
    }
}
