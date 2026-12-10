package com.xbot.kotogram.core.telegram.peers

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import com.xbot.kotogram.core.telegram.account.values
import com.xbot.kotogram.core.telegram.messages.ChatSearchRepository
import com.xbot.kotogram.core.telegram.messages.InlineBotRepository
import io.xbot.tdlib.api.BotMediaPreview
import io.xbot.tdlib.api.BotMediaPreviewInfo
import io.xbot.tdlib.api.CreateBot
import io.xbot.tdlib.api.DeleteBotMediaPreviews
import io.xbot.tdlib.api.File
import io.xbot.tdlib.api.GetBotMediaPreviewInfo
import io.xbot.tdlib.api.GetBotSimilarBots
import io.xbot.tdlib.api.GetOwnedBots
import io.xbot.tdlib.api.GetRecentInlineBots
import io.xbot.tdlib.api.LocalFile
import io.xbot.tdlib.api.Photo
import io.xbot.tdlib.api.PhotoSize
import io.xbot.tdlib.api.RemoteFile
import io.xbot.tdlib.api.StoryContentPhoto
import io.xbot.tdlib.api.UpdateAllowedBotUsernamePremiumSuffixes
import io.xbot.tdlib.api.User
import io.xbot.tdlib.api.UserStatusEmpty
import io.xbot.tdlib.api.UserTypeBot
import io.xbot.tdlib.api.Users
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test

class DefaultBotInfoRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-bot-info").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun ownedBotsAndSuffixesFollowTdlibAndANewBotJoins() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        tdLib.results[GetOwnedBots] = Users(totalCount = 1, userIds = [BOT])
        tdLib.results[CreateBot(managerBotUserId = BOT, name = "Helper", username = "helper_bot")] =
            User(id = 9, status = UserStatusEmpty, type = UserTypeBot())
        val bots = account.test.botInfoRepository

        watching(bots.ownedBots().values()) { owned ->
            owned.first { it == listOf(BOT) }
            tdLib.results[GetOwnedBots] = Users(totalCount = 2, userIds = [BOT, 9])
            bots.createBot(BOT, "Helper", "helper_bot", viaLink = false)
            owned.first { it == listOf(BOT, 9L) }
        }
        tdLib.sendUpdate(client, UpdateAllowedBotUsernamePremiumSuffixes(suffixes = ["bot"]))
        bots.allowedBotUsernamePremiumSuffixes.first { it == listOf("bot") }
    }

    @Test
    fun aBotsPreviewsTakeThisAccountsEdits() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        tdLib.results[GetBotMediaPreviewInfo(botUserId = BOT, languageCode = "en")] =
            BotMediaPreviewInfo(previews = [preview(1), preview(2), preview(3)], languageCodes = ["en"])
        val bots = account.test.botInfoRepository

        watching(bots.botMediaPreviewInfo(BOT, "en").values()) { info ->
            info.first { it?.previews?.size == 3 }
            bots.reorderBotMediaPreviews(BOT, "en", [3, 1])
            info.first { ids(it) == listOf(3, 1, 2) }
            bots.deleteBotMediaPreviews(BOT, "en", [1])

            info.first { ids(it) == listOf(3, 2) }
        }
        tdLib.requestsOf(clientOf(account.id)).first { it is DeleteBotMediaPreviews }
    }

    @Test
    fun similarAndRecentInlineBotsAreTdlibsLists() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        tdLib.results[GetBotSimilarBots(botUserId = BOT)] = Users(totalCount = 4, userIds = [6, 7])
        tdLib.results[GetRecentInlineBots] = Users(totalCount = 1, userIds = [8])

        account.test.chatSearchRepository.botSimilarBots(BOT).values().first {
            it?.items == listOf(6L, 7L) &&
                it.totalCount == 4
        }
        account.test.inlineBotRepository.recentInlineBots().values().first { it == listOf(8L) }
    }

    private fun ids(info: BotMediaPreviewInfo?) =
        info?.previews?.map { (it.content as StoryContentPhoto).photo.sizes.single().photo.id }

    private fun preview(fileId: Int) = BotMediaPreview(
        date = fileId,
        content = StoryContentPhoto(
            Photo(
                sizes = [PhotoSize(type = "x", photo = File(id = fileId, local = LocalFile(), remote = RemoteFile()))],
            ),
        ),
    )

    private companion object {
        const val BOT = 5L
    }
}
