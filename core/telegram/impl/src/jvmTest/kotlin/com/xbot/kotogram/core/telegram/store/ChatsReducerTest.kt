package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.ChatListMain
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.MessageText
import io.xbot.tdlib.api.UpdateChatReadInbox
import io.xbot.tdlib.api.UpdateChatTitle
import io.xbot.tdlib.api.UpdateMessageContent
import io.xbot.tdlib.api.UpdateMessageMentionRead
import io.xbot.tdlib.api.UpdateMessageSendSucceeded
import io.xbot.tdlib.api.UpdateNewChat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame

class ChatsReducerTest {
    private val sending = message(5, chatId = 1).copy(containsUnreadMention = true)
    private val start = AccountState().reduced(
        UpdateNewChat(chat(1, positions = [position(ChatListMain, 10)], lastMessage = sending)),
    )

    @Test
    fun aChatUpdateChangesItsField() {
        val state = start.reduced(
            UpdateChatTitle(chatId = 1, title = "Renamed"),
            UpdateChatReadInbox(chatId = 1, lastReadInboxMessageId = 4, unreadCount = 1),
        )
        val chat = state.peers.chats[1]
        assertEquals("Renamed", chat?.title)
        assertEquals(4L, chat?.lastReadInboxMessageId)
        assertEquals(1, chat?.unreadCount)
    }

    @Test
    fun anUnknownChatIsLeftAlone() {
        assertSame(start.peers, start.reduced(UpdateChatTitle(chatId = 2, title = "Nobody")).peers)
    }

    @Test
    fun aSentLastMessageReplacesTheOneBeingSent() {
        val sent = message(1_048_576, chatId = 1)
        val state = start.reduced(UpdateMessageSendSucceeded(message = sent, oldMessageId = 5))
        assertSame(sent, state.peers.chats[1]?.lastMessage)
    }

    @Test
    fun anEditedLastMessageGetsItsNewContent() {
        val edited = MessageText(text = FormattedText("edited"))
        val state = start.reduced(UpdateMessageContent(chatId = 1, messageId = 5, newContent = edited))
        assertEquals(edited, state.peers.chats[1]?.lastMessage?.content)
    }

    @Test
    fun anOlderMessageLeavesTheLastOneAlone() {
        val edited = MessageText(text = FormattedText("edited"))
        val state = start.reduced(UpdateMessageContent(chatId = 1, messageId = 4, newContent = edited))
        assertSame(sending, state.peers.chats[1]?.lastMessage)
    }

    @Test
    fun aReadMentionCountsDownAndClearsTheLastMessagesMention() {
        val state = start.reduced(UpdateMessageMentionRead(chatId = 1, messageId = 5, unreadMentionCount = 0))
        val chat = state.peers.chats[1]
        assertEquals(0, chat?.unreadMentionCount)
        assertFalse(chat?.lastMessage?.containsUnreadMention ?: true)
        assertNull(state.peers.chats[2])
    }
}
