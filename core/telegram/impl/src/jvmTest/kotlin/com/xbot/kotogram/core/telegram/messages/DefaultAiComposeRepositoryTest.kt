package com.xbot.kotogram.core.telegram.messages

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.MessageText
import io.xbot.tdlib.api.SummarizeMessage
import io.xbot.tdlib.api.TextCompositionStyle
import io.xbot.tdlib.api.UpdateDeleteMessages
import io.xbot.tdlib.api.UpdateMessageContent
import io.xbot.tdlib.api.UpdateTextCompositionStyles
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test

class DefaultAiComposeRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-ai").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun theStylesFollowTdlib() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        val ai = account.test.aiComposeRepository

        tdLib.sendUpdate(
            client,
            UpdateTextCompositionStyles(styles = [TextCompositionStyle(name = "formal", title = "Formal")]),
        )

        ai.textCompositionStyles.first { it.singleOrNull()?.name == "formal" }
    }

    @Test
    fun aSummaryStaysWithItsMessageUntilItChangesOrGoes() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.results[SummarizeMessage(chatId = CHAT, messageId = 1)] = FormattedText(text = "In short")
        tdLib.results[SummarizeMessage(chatId = CHAT, messageId = 2)] = FormattedText(text = "Briefly")
        val ai = account.test.aiComposeRepository

        watching(ai.messageSummary(CHAT, 1, "", "")) { first ->
            watching(ai.messageSummary(CHAT, 2, "", "")) { second ->
                ai.summarizeMessage(CHAT, 1, "", "")
                ai.summarizeMessage(CHAT, 2, "", "")
                first.first { it?.text == "In short" }
                second.first { it?.text == "Briefly" }
                tdLib.sendUpdate(
                    client,
                    UpdateMessageContent(chatId = CHAT, messageId = 1, newContent = MessageText(FormattedText("New"))),
                )
                tdLib.sendUpdate(client, UpdateDeleteMessages(chatId = CHAT, messageIds = [2], isPermanent = true))

                first.first { it == null }
                second.first { it == null }
            }
        }
    }

    private companion object {
        const val CHAT = 3L
    }
}
