package com.xbot.kotogram.core.telegram.messages

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import io.xbot.tdlib.api.Error
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.InputMessageText
import io.xbot.tdlib.api.MessageSendingStateFailed
import io.xbot.tdlib.api.UpdateDeleteMessages
import io.xbot.tdlib.api.UpdateMessageSendFailed
import io.xbot.tdlib.api.UpdateMessageSendSucceeded
import io.xbot.tdlib.api.UpdateNewMessage
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class PendingMessagesTest {
    private val root = Files.createTempDirectory("kotogram-pending").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun aSendIsPendingUntilTdlibSaysHowItWent() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        val repository = account.test.messagesRepository
        val first = checkNotNull(repository.sendMessage(CHAT, null, null, null, text("one")).getOrNull())
        val second = checkNotNull(repository.sendMessage(CHAT, null, null, null, text("two")).getOrNull())
        tdLib.sendUpdate(client, UpdateNewMessage(first))
        tdLib.sendUpdate(client, UpdateNewMessage(second))
        repository.pendingMessageCount.first { it[CHAT] == 2 }

        tdLib.sendUpdate(
            client,
            UpdateMessageSendSucceeded(
                message = first.copy(id = 1L shl 20, sendingState = null),
                oldMessageId = first.id,
            ),
        )
        repository.pendingMessageCount.first { it[CHAT] == 1 }

        val failed = MessageSendingStateFailed(error = Error(400, "Bad"), canRetry = true)
        tdLib.sendUpdate(
            client,
            UpdateMessageSendFailed(
                message = second.copy(sendingState = failed),
                oldMessageId = second.id,
                error = Error(400, "Bad"),
            ),
        )

        assertEquals(null, repository.pendingMessageCount.first { CHAT !in it }[CHAT])
    }

    @Test
    fun aDeletedSendIsNoLongerPending() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        val repository = account.test.messagesRepository
        val sent = checkNotNull(repository.sendMessage(CHAT, null, null, null, text("gone")).getOrNull())
        tdLib.sendUpdate(client, UpdateNewMessage(sent))
        repository.pendingMessageCount.first { it[CHAT] == 1 }

        tdLib.sendUpdate(
            client,
            UpdateDeleteMessages(chatId = CHAT, messageIds = [sent.id], isPermanent = true, fromCache = false),
        )

        repository.pendingMessageCount.first { CHAT !in it }
    }

    private fun text(value: String) = InputMessageText(text = FormattedText(value))

    private companion object {
        const val CHAT = 5L
    }
}
