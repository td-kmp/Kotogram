package com.xbot.kotogram.core.telegram.messages

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.TelegramTestRuntime
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.peers.PeerRepository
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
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
        val view = windowOf(MessageHistoryAnchor.UpperBound, count = 4).first { !it.isLoading }

        assertEquals([10, 9, 8, 7], view.numbers())
        assertFalse(view.hasLater)
        assertTrue(view.hasEarlier)
    }

    @Test
    fun tdlibsShortPagesAreFilledUp() = runTelegram(tdLib, root) {
        tdLib.historyPageLimit = 2

        val view = windowOf(MessageHistoryAnchor.UpperBound, count = 5).first { !it.isLoading }

        assertEquals([10, 9, 8, 7, 6], view.numbers())
    }

    @Test
    fun theUnreadAnchorSitsAtTheLastReadMessage() = runTelegram(tdLib, root) {
        val unread = chat(CHAT, lastMessage = numbered(10)).copy(unreadCount = 3, lastReadInboxMessageId = idOf(7))

        val view = windowOf(MessageHistoryAnchor.Unread, count = 6, chat = unread).first { !it.isLoading }

        assertEquals(idOf(7), view.anchorMessageId)
        assertEquals([10, 9, 8, 7, 6, 5], view.numbers())
        assertFalse(view.hasLater)
    }

    @Test
    fun aWindowInTheMiddleHasHalfOfItLaterAndKnowsOfMore() = runTelegram(tdLib, root) {
        val view = windowOf(MessageHistoryAnchor.Message(idOf(4)), count = 4).first { !it.isLoading }

        assertEquals([6, 5, 4, 3], view.numbers())
        assertTrue(view.hasLater)
        assertTrue(view.hasEarlier)
    }

    @Test
    fun aNewMessageAtTheEndIsShownAndLeftUnread() = runTelegram(tdLib, root) {
        watching(MessageHistoryAnchor.UpperBound) { views, client ->
            tdLib.sendUpdate(client, UpdateNewMessage(numbered(11)))

            views.filterNotNull().first { it.numbers().firstOrNull() == 11 }
            assertFalse(viewed(client).contains(idOf(11)))
        }
    }

    @Test
    fun theInteractiveReadActionReadsWhatArrivesWhileInstalled() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.sendUpdate(client, UpdateNewChat(chat(CHAT, lastMessage = numbered(10))))
        val repository = account.koinScope.get<MessageHistoryRepository>()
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
        watching(MessageHistoryAnchor.UpperBound) { views, client ->
            val scheduled = message(id = idOf(50), chatId = CHAT, date = 50, isOutgoing = true)
                .copy(schedulingState = MessageSchedulingStateSendAtDate(sendDate = 50))
            tdLib.sendUpdate(client, UpdateNewMessage(scheduled))
            tdLib.sendUpdate(client, UpdateNewMessage(numbered(11)))

            val view = views.filterNotNull().first { it.numbers().firstOrNull() == 11 }
            assertFalse(view.messages.any { it.id == scheduled.id })
        }
    }

    @Test
    fun aWindowAwayFromTheEndLeavesNewMessagesOut() = runTelegram(tdLib, root) {
        watching(MessageHistoryAnchor.Message(idOf(3)), count = 4) { views, client ->
            tdLib.sendUpdate(client, UpdateNewMessage(numbered(11)))
            tdLib.sendUpdate(client, UpdateNewMessage(numbered(12)))
            tdLib.sendUpdate(client, UpdateMessageContent(CHAT, idOf(3), MessageText(text = FormattedText("edited"))))

            val view = views.filterNotNull().first { view -> view.messages.any { it.content == EDITED } }
            assertTrue(view.hasLater)
            assertFalse(11 in view.numbers())
        }
    }

    @Test
    fun aSentMessageReplacesThePendingOne() = runTelegram(tdLib, root) {
        watching(MessageHistoryAnchor.UpperBound) { views, client ->
            val pending = message(id = idOf(10) + 1, chatId = CHAT, date = 11, isOutgoing = true)
                .copy(sendingState = MessageSendingStatePending(sendingId = 1))
            tdLib.sendUpdate(client, UpdateNewMessage(pending))
            views.filterNotNull().first { view -> view.messages.any { it.id == pending.id } }

            tdLib.sendUpdate(client, UpdateMessageSendSucceeded(message = numbered(11), oldMessageId = pending.id))

            val view = views.filterNotNull().first { it.numbers().firstOrNull() == 11 }
            assertFalse(view.messages.any { it.id == pending.id })
        }
    }

    @Test
    fun theChatStaysOpenWhileAnyOfItsWindowsIs() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.sendUpdate(client, UpdateNewChat(chat(CHAT, lastMessage = numbered(10))))
        account.koinScope.get<PeerRepository>().chat(CHAT).first { it != null }
        val repository = account.koinScope.get<MessageHistoryRepository>()
        coroutineScope {
            val first = launch { repository.messageHistory(CHAT, null, MessageHistoryAnchor.UpperBound, 4).collect {} }
            val second = launch { repository.messageHistory(CHAT, null, MessageHistoryAnchor.UpperBound, 4).collect {} }
            awaitCondition { tdLib.requestsOf(client).count { it is OpenChat } == 1 }

            first.cancel()
            first.join()
            assertEquals(0, tdLib.requestsOf(client).count { it is CloseChat })

            second.cancel()
            second.join()
            awaitCondition { tdLib.requestsOf(client).count { it is CloseChat } == 1 }
            assertEquals(1, tdLib.requestsOf(client).count { it is OpenChat })
        }
    }

    private suspend fun TelegramTestRuntime.windowOf(
        anchor: MessageHistoryAnchor,
        count: Int,
        chat: io.xbot.tdlib.api.Chat = chat(CHAT, lastMessage = numbered(10)),
    ) = signIn(userId = 1).let { account ->
        tdLib.sendUpdate(clientOf(account.id), UpdateNewChat(chat))
        val store = account.koinScope.get<AccountStore>()
        awaitCondition { store.state.value.peers.chats[CHAT] != null }
        account.koinScope.get<MessageHistoryRepository>().messageHistory(CHAT, null, anchor, count)
    }

    private suspend fun TelegramTestRuntime.watching(
        anchor: MessageHistoryAnchor,
        count: Int = 4,
        test: suspend (MutableStateFlow<MessageHistoryView?>, Int) -> Unit,
    ) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.sendUpdate(client, UpdateNewChat(chat(CHAT, lastMessage = numbered(10))))
        val store = account.koinScope.get<AccountStore>()
        awaitCondition { store.state.value.peers.chats[CHAT] != null }
        val views = MutableStateFlow<MessageHistoryView?>(null)
        coroutineScope {
            val job = launch {
                account.koinScope.get<MessageHistoryRepository>().messageHistory(CHAT, null, anchor, count)
                    .collect { if (!it.isLoading) views.value = it }
            }
            views.filterNotNull().first()
            test(views, client)
            job.cancel()
        }
    }

    private fun viewed(client: Int): List<Long> =
        tdLib.requestsOf(client).filterIsInstance<ViewMessages>().flatMap { it.messageIds }

    private fun MessageHistoryView.numbers(): List<Int> = messages.map { (it.id shr SERVER_SHIFT).toInt() }

    private fun numbered(number: Int): Message = message(id = idOf(number), chatId = CHAT, date = number)

    private fun idOf(number: Int): Long = number.toLong() shl SERVER_SHIFT

    private companion object {
        const val CHAT = 5L
        const val SERVER_SHIFT = 20
        val EDITED = MessageText(text = FormattedText("edited"))
    }
}
