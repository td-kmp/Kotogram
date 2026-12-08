package com.xbot.kotogram.core.telegram.messages

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import io.xbot.tdlib.api.AttachmentMenuBot
import io.xbot.tdlib.api.CanBotSendMessages
import io.xbot.tdlib.api.Error
import io.xbot.tdlib.api.FoundUsers
import io.xbot.tdlib.api.GetGrossingWebAppBots
import io.xbot.tdlib.api.UpdateAttachmentMenuBots
import io.xbot.tdlib.api.UpdateTrustedMiniAppBots
import io.xbot.tdlib.api.UpdateWebAppMessageSent
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultWebAppRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-web-apps").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun theMenusBotsTrustAndAClosingFollowTdlib() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        val webApps = account.test.webAppRepository

        watching(webApps.webAppMessagesSent) { sent ->
            tdLib.sendUpdate(
                client,
                UpdateAttachmentMenuBots(bots = [AttachmentMenuBot(botUserId = BOT, name = "Shop")]),
            )
            tdLib.sendUpdate(client, UpdateTrustedMiniAppBots(botUserIds = [BOT]))
            webApps.attachmentMenuBots.first { it.singleOrNull()?.botUserId == BOT }
            webApps.trustedMiniAppBotIds.first { it == listOf(BOT) }
            tdLib.sendUpdate(client, UpdateWebAppMessageSent(webAppLaunchId = 42))

            sent.first { it?.contains(42L) == true }
            webApps.acknowledgeWebAppMessageSent(42)
            sent.first { it?.isEmpty() == true }
        }
    }

    @Test
    fun theGrossingAppsLoadPageByPageAndABotMayBeBarred() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        tdLib.results[GetGrossingWebAppBots(limit = 50)] = FoundUsers(userIds = [BOT, 6], nextOffset = "2")
        tdLib.results[GetGrossingWebAppBots(offset = "2", limit = 50)] = FoundUsers(userIds = [6, 7])
        tdLib.results[CanBotSendMessages(botUserId = BOT)] = Error(404, "Not Found")
        val webApps = account.test.webAppRepository

        val grossing = webApps.grossingWebAppBotsContext().viewed()
        grossing.state.first { it.items == [BOT, 6L] }
        grossing.loadMore()
        grossing.state.first { it.items == [BOT, 6L, 7L] }
        grossing.close()
        assertEquals(false, webApps.canBotSendMessages(BOT).getOrNull())
    }

    private companion object {
        const val BOT = 5L
    }
}
