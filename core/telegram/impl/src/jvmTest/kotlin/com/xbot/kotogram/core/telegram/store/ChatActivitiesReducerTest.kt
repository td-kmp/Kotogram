package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.ChatActionCancel
import io.xbot.tdlib.api.ChatActionTyping
import io.xbot.tdlib.api.ChatActionUploadingPhoto
import io.xbot.tdlib.api.MessageSenderUser
import io.xbot.tdlib.api.MessageTopicForum
import io.xbot.tdlib.api.UpdateChatAction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ChatActivitiesReducerTest {
    private val alice = MessageSenderUser(userId = 1)
    private val bob = MessageSenderUser(userId = 2)
    private val topic = MessageTopicForum(forumTopicId = 3)

    @Test
    fun anActionIsPerSenderAndTopicAndTheLatestWins() {
        val state = AccountState().reduced(
            UpdateChatAction(chatId = FORUM, topicId = null, senderId = alice, action = ChatActionTyping),
            UpdateChatAction(chatId = FORUM, topicId = topic, senderId = alice, action = ChatActionTyping),
            UpdateChatAction(chatId = FORUM, topicId = null, senderId = bob, action = ChatActionTyping),
            UpdateChatAction(chatId = FORUM, topicId = null, senderId = alice, action = ChatActionUploadingPhoto(50)),
        )
        val activities = state.chatActivities[FORUM].orEmpty()
        assertEquals(3, activities.size)
        assertEquals(
            ChatActionUploadingPhoto(50),
            activities.single {
                it.senderId == alice && it.topicId == null
            }.action,
        )
    }

    @Test
    fun theLastCancelForgetsTheChat() {
        val state = AccountState().reduced(
            UpdateChatAction(chatId = FORUM, topicId = null, senderId = alice, action = ChatActionTyping),
            UpdateChatAction(chatId = FORUM, topicId = null, senderId = alice, action = ChatActionCancel),
        )
        assertNull(state.chatActivities[FORUM])
    }
}
