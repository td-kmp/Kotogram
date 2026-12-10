package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.ChatNotificationSettings
import io.xbot.tdlib.api.ForumTopicIcon
import io.xbot.tdlib.api.ForumTopicInfo
import io.xbot.tdlib.api.ForumTopics
import io.xbot.tdlib.api.MessageSenderUser
import io.xbot.tdlib.api.UpdateDeleteMessages
import io.xbot.tdlib.api.UpdateForumTopic
import io.xbot.tdlib.api.UpdateForumTopicInfo
import io.xbot.tdlib.api.UpdateNewMessage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ForumTopicsReducerTest {
    private val older = topic(1, lastMessage = message(id = 1L shl 20, date = 100, topicId = 1), order = order(100, 1))
    private val newer = topic(2, lastMessage = message(id = 2L shl 20, date = 200, topicId = 2), order = order(200, 2))
    private val pinned =
        topic(3, lastMessage = message(id = 3L shl 20, date = 50, topicId = 3), order = order(50, 3), isPinned = true)
    private val loaded = page(older, newer, pinned)

    @Test
    fun aPageListsPinnedTopicsFirstThenTheLatest() {
        assertEquals([3, 2, 1], loaded.forumTopics[FORUM]?.topicIds)
    }

    @Test
    fun anEmptyPageEndsTheList() {
        val state = loaded.copy(
            forumTopics = loaded.forumTopics.withForumTopicsPage(FORUM, ForumTopicsOffset(1, 1, 1), topicsOf()),
        )
        assertNull(state.forumTopics[FORUM]?.nextOffset)
    }

    @Test
    fun aNewIncomingMessageMovesItsTopicUpAndCountsIt() {
        val state = loaded.reduced(UpdateNewMessage(message(id = 4L shl 20, date = 300, topicId = 1)))
        val topic = state.forumTopics[FORUM]?.topics?.get(1)
        assertEquals([3, 1, 2], state.forumTopics[FORUM]?.topicIds)
        assertEquals(1, topic?.unreadCount)
        assertEquals(order(300, 4), topic?.order)
    }

    @Test
    fun aTopicReadToItsLastMessageHasNothingUnread() {
        val unread = loaded.reduced(UpdateNewMessage(message(id = 4L shl 20, date = 300, topicId = 1)))
        val state = unread.reduced(read(topicId = 1, upTo = 4L shl 20))
        assertEquals(0, state.forumTopics[FORUM]?.topics?.get(1)?.unreadCount)
        assertTrue(state.forumTopics[FORUM]?.staleTopicIds.orEmpty().isEmpty())
    }

    @Test
    fun aPartlyReadTopicIsAskedForAgain() {
        val unread = loaded.reduced(
            UpdateNewMessage(message(id = 4L shl 20, date = 300, topicId = 1)),
            UpdateNewMessage(message(id = 5L shl 20, date = 301, topicId = 1)),
        )
        val state = unread.reduced(read(topicId = 1, upTo = 4L shl 20))
        assertEquals(setOf(1), state.forumTopics[FORUM]?.staleTopicIds?.toSet())
    }

    @Test
    fun aDeletedLastMessageMakesItsTopicStale() {
        val state = loaded.reduced(
            UpdateDeleteMessages(chatId = FORUM, messageIds = [2L shl 20], isPermanent = true, fromCache = false),
        )
        assertEquals(setOf(2), state.forumTopics[FORUM]?.staleTopicIds?.toSet())
    }

    @Test
    fun anUnknownTopicIsAskedForAndAFetchedOneIsNoLongerStale() {
        val info = ForumTopicInfo(
            chatId = FORUM,
            forumTopicId = 9,
            name = "New",
            icon = ForumTopicIcon(color = 0, customEmojiId = 0L),
            creatorId = MessageSenderUser(userId = 1),
        )
        val stale = loaded.reduced(UpdateForumTopicInfo(info = info))
        assertEquals(setOf(9), stale.forumTopics[FORUM]?.staleTopicIds?.toSet())
        val fetched = stale.copy(forumTopics = stale.forumTopics.withForumTopic(FORUM, topic(9)))
        assertTrue(fetched.forumTopics[FORUM]?.staleTopicIds.orEmpty().isEmpty())
        assertTrue(9 in fetched.forumTopics[FORUM]?.topicIds.orEmpty())
    }

    @Test
    fun aPageKeepsAReadStateThisClientSawLater() {
        val read = loaded.reduced(read(topicId = 1, upTo = 1L shl 20))
        val stalePage = topic(1, lastMessage = older.lastMessage, order = older.order, unreadCount = 3)
        val state = read.copy(
            forumTopics = read.forumTopics.withForumTopicsPage(FORUM, ForumTopicsOffset.First, topicsOf(stalePage)),
        )
        assertEquals(1L shl 20, state.forumTopics[FORUM]?.topics?.get(1)?.lastReadInboxMessageId)
        assertEquals(0, state.forumTopics[FORUM]?.topics?.get(1)?.unreadCount)
    }

    private fun page(vararg topics: io.xbot.tdlib.api.ForumTopic) = AccountState().let {
        it.copy(forumTopics = it.forumTopics.withForumTopicsPage(FORUM, ForumTopicsOffset.First, topicsOf(*topics)))
    }

    private fun topicsOf(vararg topics: io.xbot.tdlib.api.ForumTopic) = ForumTopics(
        totalCount = topics.size,
        topics = topics.toList(),
        nextOffsetDate = 1,
        nextOffsetMessageId = 1,
        nextOffsetForumTopicId = 1,
    )

    private fun read(
        topicId: Int,
        upTo: Long,
    ) = UpdateForumTopic(
        chatId = FORUM,
        forumTopicId = topicId,
        isPinned = false,
        lastReadInboxMessageId = upTo,
        lastReadOutboxMessageId = 0,
        unreadMentionCount = 0,
        unreadReactionCount = 0,
        unreadPollVoteCount = 0,
        notificationSettings = ChatNotificationSettings(),
    )

    private fun order(
        date: Int,
        serverId: Long,
    ): Long = (date.toLong() shl Int.SIZE_BITS) + serverId
}
