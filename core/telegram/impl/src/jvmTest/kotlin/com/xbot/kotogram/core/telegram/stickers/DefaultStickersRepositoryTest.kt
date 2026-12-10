package com.xbot.kotogram.core.telegram.stickers

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import io.xbot.tdlib.api.Animation
import io.xbot.tdlib.api.Animations
import io.xbot.tdlib.api.Chat
import io.xbot.tdlib.api.ChatAvailableReactionsAll
import io.xbot.tdlib.api.ChatNotificationSettings
import io.xbot.tdlib.api.ChatPermissions
import io.xbot.tdlib.api.ChatTypePrivate
import io.xbot.tdlib.api.File
import io.xbot.tdlib.api.GetInlineQueryResults
import io.xbot.tdlib.api.GetInstalledStickerSets
import io.xbot.tdlib.api.GetRecentStickers
import io.xbot.tdlib.api.GetSavedAnimations
import io.xbot.tdlib.api.InlineQueryResults
import io.xbot.tdlib.api.LocalFile
import io.xbot.tdlib.api.OptionValueString
import io.xbot.tdlib.api.RemoteFile
import io.xbot.tdlib.api.SearchPublicChat
import io.xbot.tdlib.api.Sticker
import io.xbot.tdlib.api.StickerFormatWebp
import io.xbot.tdlib.api.StickerFullTypeRegular
import io.xbot.tdlib.api.StickerSetInfo
import io.xbot.tdlib.api.StickerSets
import io.xbot.tdlib.api.StickerTypeRegular
import io.xbot.tdlib.api.Stickers
import io.xbot.tdlib.api.UpdateDiceEmojis
import io.xbot.tdlib.api.UpdateInstalledStickerSets
import io.xbot.tdlib.api.UpdateOption
import io.xbot.tdlib.api.UpdateRecentStickers
import io.xbot.tdlib.api.UpdateSavedAnimations
import io.xbot.tdlib.api.VideoChat
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultStickersRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-stickers").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun recentStickersAreAskedAgainWhenTheirIdsChange() = runTelegram(tdLib, root) {
        tdLib.results[GetRecentStickers(isAttached = false)] = Stickers([sticker(1)])
        val account = signIn(userId = 1)
        val stickers = account.test.stickersRepository
        stickers.recentStickers.first { it.map(Sticker::id) == listOf(1L) }

        tdLib.results[GetRecentStickers(isAttached = false)] = Stickers([sticker(2), sticker(1)])
        tdLib.sendUpdate(clientOf(account.id), UpdateRecentStickers(isAttached = false, stickerIds = [2, 1]))

        stickers.recentStickers.first { it.map(Sticker::id) == listOf(2L, 1L) }
    }

    @Test
    fun savedGifsAndInstalledSetsFollowTdlib() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        val stickers = account.test.stickersRepository
        tdLib.results[GetSavedAnimations] = Animations([Animation(animation = file(3))])
        tdLib.results[GetInstalledStickerSets(StickerTypeRegular)] =
            StickerSets(sets = [StickerSetInfo(id = 4, stickerType = StickerTypeRegular)])

        tdLib.sendUpdate(client, UpdateSavedAnimations(animationIds = [3]))
        tdLib.sendUpdate(client, UpdateInstalledStickerSets(StickerTypeRegular, stickerSetIds = [4]))
        tdLib.sendUpdate(client, UpdateDiceEmojis(emojis = ["🎲"]))

        stickers.savedAnimations.first { it.singleOrNull()?.animation?.id == 3 }
        stickers.installedStickerSets(StickerTypeRegular).first { it.singleOrNull()?.id == 4L }
        stickers.diceEmojis.first { it == listOf("🎲") }
    }

    @Test
    fun aGifSearchAsksTheBotTdlibNames() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        tdLib.sendUpdate(clientOf(account.id), UpdateOption("animation_search_bot_username", OptionValueString("gif")))
        tdLib.results[SearchPublicChat(username = "gif")] = Chat(
            id = BOT,
            type = ChatTypePrivate(userId = BOT),
            permissions = ChatPermissions(),
            notificationSettings = ChatNotificationSettings(),
            availableReactions = ChatAvailableReactionsAll(),
            videoChat = VideoChat(),
        )
        tdLib.results[GetInlineQueryResults(botUserId = BOT, chatId = CHAT, query = "cat")] =
            InlineQueryResults(inlineQueryId = 7)
        val stickers = account.test.stickersRepository

        var results = stickers.searchGifs(CHAT, "cat", offset = "")
        while (results.isLeft()) {
            delay(10)
            results = stickers.searchGifs(CHAT, "cat", offset = "")
        }

        assertEquals(7L, results.getOrNull()?.inlineQueryId)
    }

    private fun sticker(id: Long) = Sticker(
        id = id,
        format = StickerFormatWebp,
        fullType = StickerFullTypeRegular(),
        sticker = file(id.toInt()),
    )

    private fun file(id: Int) = File(id = id, local = LocalFile(), remote = RemoteFile())

    private companion object {
        const val BOT = 99L
        const val CHAT = 5L
    }
}
