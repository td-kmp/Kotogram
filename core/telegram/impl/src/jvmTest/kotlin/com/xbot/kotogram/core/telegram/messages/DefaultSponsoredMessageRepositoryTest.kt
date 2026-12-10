package com.xbot.kotogram.core.telegram.messages

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import io.xbot.tdlib.api.AdvertisementSponsor
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.GetChatSponsoredMessages
import io.xbot.tdlib.api.MessageText
import io.xbot.tdlib.api.ReportChatSponsoredMessage
import io.xbot.tdlib.api.ReportSponsoredResultOk
import io.xbot.tdlib.api.SponsoredMessage
import io.xbot.tdlib.api.SponsoredMessages
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test

class DefaultSponsoredMessageRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-sponsored").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun aReportedMessageLeavesTheChat() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        tdLib.results[GetChatSponsoredMessages(chatId = CHAT)] =
            SponsoredMessages(messages = [sponsored(1), sponsored(2)], messagesBetween = 10)
        tdLib.results[ReportChatSponsoredMessage(chatId = CHAT, messageId = 1, optionId = OPTION)] =
            ReportSponsoredResultOk
        val sponsored = account.test.sponsoredMessageRepository

        watching(sponsored.chatSponsoredMessages(CHAT)) { messages ->
            messages.first { it?.messages?.size == 2 }
            sponsored.reportChatSponsoredMessage(CHAT, messageId = 1, optionId = OPTION)

            messages.first { it?.messages?.map(SponsoredMessage::messageId) == listOf(2L) }
        }
    }

    private fun sponsored(messageId: Long) = SponsoredMessage(
        messageId = messageId,
        content = MessageText(text = FormattedText(text = "ad")),
        sponsor = AdvertisementSponsor(),
    )

    private companion object {
        const val CHAT = -7L
        val OPTION = byteArrayOf()
    }
}
