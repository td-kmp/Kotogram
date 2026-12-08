package com.xbot.kotogram.core.telegram.messages

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.TelegramTestRuntime
import com.xbot.kotogram.core.telegram.account.TestAccountGraph
import com.xbot.kotogram.core.telegram.account.isLoaded
import com.xbot.kotogram.core.telegram.account.items
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.chat
import com.xbot.kotogram.core.telegram.store.message
import io.xbot.tdlib.api.CloseChat
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.MessageSchedulingStateSendAtDate
import io.xbot.tdlib.api.MessageSendingStatePending
import io.xbot.tdlib.api.MessageText
import io.xbot.tdlib.api.OpenChat
import io.xbot.tdlib.api.UpdateMessageContent
import io.xbot.tdlib.api.UpdateMessageSendSucceeded
import io.xbot.tdlib.api.UpdateNewChat
import io.xbot.tdlib.api.UpdateNewMessage
import io.xbot.tdlib.api.ViewMessages
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DefaultMessageHistoryRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-history").toString()
    private val tdLib = FakeTdLib().apply { chatHistories[CHAT] = (10 downTo 1).map(::numbered) }

    @Test
    fun theUpperBoundIsTheLatestMessages() = runTelegram(tdLib, root) {
        val history = historyOf(MessageHistoryAnchor.UpperBound, count = 4).history

        assertEquals([10, 9, 8, 7], history.numbers())
        assertFalse(history.hasLater.value)
        assertTrue(history.hasEarlier.value)
        history.close()
    }

    @Test
    fun tdlibsShortPagesAreFilledUp() = runTelegram(tdLib, root) {
        tdLib.historyPageLimit = 2

        val history = historyOf(MessageHistoryAnchor.UpperBound, count = 5).history

        assertEquals([10, 9, 8, 7, 6], history.numbers())
        history.close()
    }

    @Test
    fun theUnreadAnchorSitsAtTheLastReadMessage() = runTelegram(tdLib, root) {
        val unread = chat(CHAT, lastMessage = numbered(10)).copy(unreadCount = 3, lastReadInboxMessageId = idOf(7))

        val history = historyOf(MessageHistoryAnchor.Unread, count = 6, chat = unread).history

        assertEquals(idOf(7), history.anchorMessageId.value)
        assertEquals([10, 9, 8, 7, 6, 5], history.numbers())
        assertFalse(history.hasLater.value)
        history.close()
    }

    @Test
    fun aHistoryInTheMiddleHasHalfOfItLaterAndKnowsOfMore() = runTelegram(tdLib, root) {
        val history = historyOf(MessageHistoryAnchor.Message(idOf(4)), count = 4).history

        assertEquals([6, 5, 4, 3], history.numbers())
        assertTrue(history.hasLater.value)
        assertTrue(history.hasEarlier.value)
        history.close()
    }

    @Test
    fun aHistoryPagesBothWaysFromItsAnchor() = runTelegram(tdLib, root) {
        val history = historyOf(MessageHistoryAnchor.Message(idOf(4)), count = 4).history

        history.loadLater()
        history.state.first { history.numbers() == [10, 9, 8, 7, 6, 5, 4, 3] }
        assertFalse(history.hasLater.value)
        history.loadEarlier()
        history.state.first { history.numbers() == (10 downTo 1).toList() }
        assertFalse(history.hasEarlier.value)
        history.close()
    }

    @Test
    fun aNewMessageAtTheEndIsShownAndLeftUnread() = runTelegram(tdLib, root) {
        val (history, client) = historyOf(MessageHistoryAnchor.UpperBound, count = 4)

        tdLib.sendUpdate(client, UpdateNewMessage(numbered(11)))

        history.state.first { history.numbers().firstOrNull() == 11 }
        assertFalse(viewed(client).contains(idOf(11)))
        history.close()
    }

    @Test
    fun theInteractiveReadActionReadsWhatArrivesWhileInstalled() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.sendUpdate(client, UpdateNewChat(chat(CHAT, lastMessage = numbered(10))))
        val repository = account.test.messageHistoryRepository
        coroutineScope {
            val action = launch { repository.installInteractiveReadMessagesAction(CHAT, null) }
            awaitCondition { tdLib.requestsOf(client).any { it is OpenChat } }
            tdLib.sendUpdate(client, UpdateNewMessage(numbered(11)))
            tdLib.sendUpdate(client, UpdateNewMessage(numbered(12).copy(isOutgoing = true)))
            awaitCondition { viewed(client).contains(idOf(11)) }

            action.cancel()
            action.join()
            tdLib.sendUpdate(client, UpdateNewMessage(numbered(13)))

            awaitCondition { tdLib.requestsOf(client).any { it is CloseChat } }
            assertEquals([idOf(11)], viewed(client))
        }
    }

    @Test
    fun aScheduledMessageStaysOutOfTheHistory() = runTelegram(tdLib, root) {
        val (history, client) = historyOf(MessageHistoryAnchor.UpperBound, count = 4)
        val scheduled = message(id = idOf(50), chatId = CHAT, date = 50, isOutgoing = true)
            .copy(schedulingState = MessageSchedulingStateSendAtDate(sendDate = 50))

        tdLib.sendUpdate(client, UpdateNewMessage(scheduled))
        tdLib.sendUpdate(client, UpdateNewMessage(numbered(11)))

        history.state.first { history.numbers().firstOrNull() == 11 }
        assertFalse(history.state.value.items.any { it.id == scheduled.id })
        history.close()
    }

    @Test
    fun aHistoryAwayFromTheEndLeavesNewMessagesOut() = runTelegram(tdLib, root) {
        val (history, client) = historyOf(MessageHistoryAnchor.Message(idOf(3)), count = 4)

        tdLib.sendUpdate(client, UpdateNewMessage(numbered(11)))
        tdLib.sendUpdate(client, UpdateNewMessage(numbered(12)))
        tdLib.sendUpdate(client, UpdateMessageContent(CHAT, idOf(3), EDITED))

        history.state.first { state -> state.items.any { it.content == EDITED } }
        assertTrue(history.hasLater.value)
        assertFalse(11 in history.numbers())
        history.close()
    }

    @Test
    fun aSentMessageReplacesThePendingOne() = runTelegram(tdLib, root) {
        val (history, client) = historyOf(MessageHistoryAnchor.UpperBound, count = 4)
        val pending = message(id = idOf(10) + 1, chatId = CHAT, date = 11, isOutgoing = true)
            .copy(sendingState = MessageSendingStatePending(sendingId = 1))
        tdLib.sendUpdate(client, UpdateNewMessage(pending))
        history.state.first { state -> state.items.any { it.id == pending.id } }

        tdLib.sendUpdate(client, UpdateMessageSendSucceeded(message = numbered(11), oldMessageId = pending.id))

        history.state.first { history.numbers().firstOrNull() == 11 }
        assertFalse(history.state.value.items.any { it.id == pending.id })
        history.close()
    }

    @Test
    fun theChatStaysOpenWhileAnyOfItsHistoriesIs() = runTelegram(tdLib, root) {
        val (first, client) = historyOf(MessageHistoryAnchor.UpperBound, count = 4)
        val second = graphOf(client).messageHistoryRepository
            .messageHistoryContext(CHAT, null, MessageHistoryAnchor.UpperBound, 4)
        awaitCondition { tdLib.requestsOf(client).count { it is OpenChat } == 1 }

        first.close()
        assertEquals(0, tdLib.requestsOf(client).count { it is CloseChat })

        second.close()
        awaitCondition { tdLib.requestsOf(client).count { it is CloseChat } == 1 }
        assertEquals(1, tdLib.requestsOf(client).count { it is OpenChat })
    }

    private suspend fun TelegramTestRuntime.historyOf(
        anchor: MessageHistoryAnchor,
        count: Int,
        chat: io.xbot.tdlib.api.Chat = chat(CHAT, lastMessage = numbered(10)),
    ): OpenedHistory {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.sendUpdate(client, UpdateNewChat(chat))
        val store = account.test.accountStore
        awaitCondition { store.state.value.peers.chats[CHAT] != null }
        graphs[client] = account.test
        val history = account.test.messageHistoryRepository.messageHistoryContext(CHAT, null, anchor, count)
        history.state.first { it.isLoaded }
        return OpenedHistory(history, client)
    }

    private fun graphOf(client: Int) = checkNotNull(graphs[client])

    private fun viewed(client: Int): List<Long> =
        tdLib.requestsOf(client).filterIsInstance<ViewMessages>().flatMap { it.messageIds }

    private fun MessageHistoryContext.numbers(): List<Int> = state.value.items.map { (it.id shr SERVER_SHIFT).toInt() }

    private fun numbered(number: Int): Message = message(id = idOf(number), chatId = CHAT, date = number)

    private fun idOf(number: Int): Long = number.toLong() shl SERVER_SHIFT

    private val graphs = HashMap<Int, TestAccountGraph>()

    private data class OpenedHistory(
        val history: MessageHistoryContext,
        val client: Int,
    )

    private companion object {
        const val CHAT = 5L
        const val SERVER_SHIFT = 20
        val EDITED = MessageText(text = FormattedText("edited"))
    }
}
