package com.xbot.kotogram.core.telegram.messages

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.store.FORUM
import com.xbot.kotogram.core.telegram.store.chat
import com.xbot.kotogram.core.telegram.store.message
import com.xbot.kotogram.core.telegram.store.position
import com.xbot.kotogram.core.telegram.store.topic
import io.xbot.tdlib.api.ChatListMain
import io.xbot.tdlib.api.ForumTopic
import io.xbot.tdlib.api.ForumTopics
import io.xbot.tdlib.api.GetForumTopics
import io.xbot.tdlib.api.UpdateDeleteMessages
import io.xbot.tdlib.api.UpdateNewChat
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultChatListRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-chat-list").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun aListIsItsChatsInTdlibsOrder() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.sendUpdate(client, UpdateNewChat(chat(1, positions = [position(ChatListMain, 10)])))
        tdLib.sendUpdate(client, UpdateNewChat(chat(2, positions = [position(ChatListMain, 20)])))

        val rows = account.koinScope.get<ChatListRepository>().chatList(ChatListMain, count = 50).first { it.size == 2 }

        assertEquals([2L, 1L], rows.map { it.chat.id })
    }

    @Test
    fun aListIsCutToWhatTheScreenAsksFor() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        for (id in 1L..5L) {
            tdLib.sendUpdate(
                client,
                UpdateNewChat(chat(id, positions = [position(ChatListMain, id * 10)])),
            )
        }
        val repository = account.koinScope.get<ChatListRepository>()
        repository.chatList(ChatListMain, count = 50).first { it.size == 5 }

        val head = repository.chatList(ChatListMain, count = 2).first()

        assertEquals([5L, 4L], head.map { it.chat.id })
    }

    @Test
    fun theEndOfAListIsNoMore() = runTelegram(tdLib, root) {
        val repository = signIn(userId = 1).koinScope.get<ChatListRepository>()

        assertEquals(false, repository.loadMore(ChatListMain).getOrNull())
    }

    @Test
    fun aForumsTopicsComePageByPageUntilAnEmptyOne() = runTelegram(tdLib, root) {
        tdLib.forumTopicPages[FORUM] = ArrayDeque([pageOf(topic(1), topic(2)), pageOf(topic(3))])
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.sendUpdate(client, UpdateNewChat(chat(FORUM)))
        val repository = account.koinScope.get<ChatListRepository>()

        assertEquals(true, repository.loadMoreForumTopics(FORUM).getOrNull())
        assertEquals(true, repository.loadMoreForumTopics(FORUM).getOrNull())
        assertEquals(false, repository.loadMoreForumTopics(FORUM).getOrNull())
        assertEquals(false, repository.loadMoreForumTopics(FORUM).getOrNull())

        val rows = repository.forumTopicList(FORUM).first { it.size == 3 }
        assertEquals(setOf(1, 2, 3), rows.mapNotNull { it.topic?.info?.forumTopicId }.toSet())
        assertEquals(3, tdLib.requestsOf(client).count { it is GetForumTopics })
    }

    @Test
    fun aTopicWhoseLastMessageWentIsAskedForAgain() = runTelegram(tdLib, root) {
        val fresh = topic(1, lastMessage = message(id = 5L shl 20, topicId = 1, text = "fresh"))
        tdLib.forumTopicPages[FORUM] =
            ArrayDeque([pageOf(topic(1, lastMessage = message(id = 1L shl 20, topicId = 1)), topic(2))])
        tdLib.forumTopics[FORUM to 1] = fresh
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.sendUpdate(client, UpdateNewChat(chat(FORUM)))
        val repository = account.koinScope.get<ChatListRepository>()
        repository.loadMoreForumTopics(FORUM)

        tdLib.sendUpdate(
            client,
            UpdateDeleteMessages(chatId = FORUM, messageIds = [1L shl 20], isPermanent = true, fromCache = false),
        )

        val rows = repository.forumTopicList(FORUM).first { rows -> rows.any { it.topic == fresh } }
        assertEquals(2, rows.size)
    }

    private fun pageOf(vararg topics: ForumTopic) = ForumTopics(
        totalCount = topics.size,
        topics = topics.toList(),
        nextOffsetDate = 1,
        nextOffsetMessageId = 1,
        nextOffsetForumTopicId = topics.last().info.forumTopicId,
    )
}
