package com.xbot.kotogram.core.telegram.messages

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import com.xbot.kotogram.core.telegram.store.message
import io.xbot.tdlib.api.EditMessageSchedulingState
import io.xbot.tdlib.api.GetChatScheduledMessages
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.MessageSchedulingStateSendAtDate
import io.xbot.tdlib.api.Messages
import io.xbot.tdlib.api.UpdateDeleteMessages
import io.xbot.tdlib.api.UpdateMessageSendSucceeded
import io.xbot.tdlib.api.UpdateNewMessage
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertTrue

class DefaultScheduledMessageRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-scheduled").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun theListFollowsTdlibsUpdates() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.results[GetChatScheduledMessages(chatId = CHAT)] = Messages(totalCount = 1, messages = [scheduled(10)])
        val ids = MutableStateFlow<List<Long>?>(null)
        coroutineScope {
            val job = launch {
                account.test.scheduledMessageRepository.scheduledMessages(CHAT)
                    .collect { messages -> ids.value = messages.map(Message::id) }
            }
            ids.first { it == listOf(10L) }

            tdLib.sendUpdate(client, UpdateNewMessage(message(30, chatId = CHAT)))
            tdLib.sendUpdate(client, UpdateNewMessage(scheduled(20)))
            ids.first { it == listOf(20L, 10L) }

            tdLib.sendUpdate(client, UpdateMessageSendSucceeded(scheduled(40), oldMessageId = 20))
            ids.first { it == listOf(40L, 10L) }

            tdLib.sendUpdate(client, UpdateDeleteMessages(chatId = CHAT, messageIds = [10], isPermanent = true))
            ids.first { it == listOf(40L) }
            job.cancel()
        }
    }

    @Test
    fun sendingNowClearsTheSchedulingState() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)

        account.test.scheduledMessageRepository.editMessageSchedulingState(CHAT, 10, schedulingState = null)

        assertTrue(
            EditMessageSchedulingState(CHAT, 10, schedulingState = null) in tdLib.requestsOf(clientOf(account.id)),
        )
    }

    private fun scheduled(id: Long): Message =
        message(id, chatId = CHAT).copy(schedulingState = MessageSchedulingStateSendAtDate(sendDate = 2_000))

    private companion object {
        const val CHAT = 5L
    }
}
