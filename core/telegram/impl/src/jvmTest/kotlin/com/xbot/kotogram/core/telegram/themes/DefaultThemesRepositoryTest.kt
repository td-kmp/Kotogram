package com.xbot.kotogram.core.telegram.themes

import com.xbot.kotogram.core.telegram.account.FakeTdLib
import com.xbot.kotogram.core.telegram.account.runTelegram
import com.xbot.kotogram.core.telegram.account.test
import com.xbot.kotogram.core.telegram.account.values
import io.xbot.tdlib.api.Background
import io.xbot.tdlib.api.BackgroundFillSolid
import io.xbot.tdlib.api.BackgroundTypeFill
import io.xbot.tdlib.api.Backgrounds
import io.xbot.tdlib.api.BuiltInThemeClassic
import io.xbot.tdlib.api.EmojiChatTheme
import io.xbot.tdlib.api.File
import io.xbot.tdlib.api.GetGiftChatThemes
import io.xbot.tdlib.api.GetInstalledBackgrounds
import io.xbot.tdlib.api.GiftChatTheme
import io.xbot.tdlib.api.GiftChatThemes
import io.xbot.tdlib.api.InputBackgroundRemote
import io.xbot.tdlib.api.InputChatThemeGift
import io.xbot.tdlib.api.LocalFile
import io.xbot.tdlib.api.RemoteFile
import io.xbot.tdlib.api.SetDefaultBackground
import io.xbot.tdlib.api.Sticker
import io.xbot.tdlib.api.StickerFormatWebp
import io.xbot.tdlib.api.StickerFullTypeRegular
import io.xbot.tdlib.api.ThemeSettings
import io.xbot.tdlib.api.UpdateDefaultBackground
import io.xbot.tdlib.api.UpdateEmojiChatThemes
import io.xbot.tdlib.api.UpgradedGift
import io.xbot.tdlib.api.UpgradedGiftAttributeRarityRare
import io.xbot.tdlib.api.UpgradedGiftBackdrop
import io.xbot.tdlib.api.UpgradedGiftBackdropColors
import io.xbot.tdlib.api.UpgradedGiftModel
import io.xbot.tdlib.api.UpgradedGiftSymbol
import kotlinx.coroutines.flow.first
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultThemesRepositoryTest {
    private val root = Files.createTempDirectory("kotogram-themes").toString()
    private val tdLib = FakeTdLib()

    @Test
    fun emojiThemesAndDefaultBackgroundsFollowTdlib() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        val client = clientOf(account.id)
        val themes = account.test.themesRepository

        tdLib.sendUpdate(client, UpdateEmojiChatThemes(chatThemes = [EmojiChatTheme("🏠", SETTINGS, SETTINGS)]))
        tdLib.sendUpdate(client, UpdateDefaultBackground(forDarkTheme = true, background = background(3)))

        themes.emojiChatThemes.first { it.singleOrNull()?.name == "🏠" }
        themes.defaultBackgrounds.first { it.dark?.id == 3L && it.light == null }
    }

    @Test
    fun aRemovedBackgroundLeavesAndANewDefaultIsOrderedByTdlib() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        tdLib.results[GetInstalledBackgrounds(forDarkTheme = false)] = Backgrounds([background(1), background(2)])
        val newDefault = SetDefaultBackground(background = InputBackgroundRemote(backgroundId = 3), type = null)
        tdLib.results[newDefault] = background(3)
        val themes = account.test.themesRepository

        watching(themes.installedBackgrounds(forDarkTheme = false).values()) { installed ->
            installed.first { it?.size == 2 }
            themes.removeInstalledBackground(1)
            installed.first { it?.map(Background::id) == listOf(2L) }
            tdLib.results[GetInstalledBackgrounds(forDarkTheme = false)] = Backgrounds([background(3), background(2)])
            themes.setDefaultBackground(newDefault.background, type = null, forDarkTheme = false)

            installed.first { it?.map(Background::id) == listOf(3L, 2L) }
        }
    }

    @Test
    fun aGiftThemeSetForAChatBecomesItsOnlyOne() = runTelegram(tdLib, root) {
        val account = signIn(userId = 1)
        tdLib.results[GetGiftChatThemes(limit = 50)] =
            GiftChatThemes(themes = [giftTheme(1, "a"), giftTheme(2, "b", usedThemeChatId = CHAT)], nextOffset = "2")
        tdLib.results[GetGiftChatThemes(offset = "2", limit = 50)] = GiftChatThemes(themes = [giftTheme(3, "c")])
        val themes = account.test.themesRepository

        val gifts = themes.giftChatThemesContext().viewed()
        gifts.state.first { it.items.size == 2 }
        gifts.loadMore()
        gifts.state.first { it.items.size == 3 }
        themes.setChatTheme(CHAT, InputChatThemeGift(name = "a"))

        gifts.state.first { state -> state.items.map { it.gift.usedThemeChatId } == [CHAT, 0L, 0L] }
        gifts.close()
    }

    private fun background(id: Long) = Background(id = id, type = BackgroundTypeFill(BackgroundFillSolid(color = 0)))

    private fun giftTheme(
        id: Long,
        name: String,
        usedThemeChatId: Long = 0,
    ) = GiftChatTheme(
        gift = UpgradedGift(
            id = id,
            name = name,
            usedThemeChatId = usedThemeChatId,
            model = UpgradedGiftModel(sticker = sticker(id), rarity = UpgradedGiftAttributeRarityRare),
            symbol = UpgradedGiftSymbol(sticker = sticker(id), rarity = UpgradedGiftAttributeRarityRare),
            backdrop = UpgradedGiftBackdrop(
                colors = UpgradedGiftBackdropColors(),
                rarity = UpgradedGiftAttributeRarityRare,
            ),
        ),
        lightSettings = SETTINGS,
        darkSettings = SETTINGS,
    )

    private fun sticker(id: Long) = Sticker(
        id = id,
        format = StickerFormatWebp,
        fullType = StickerFullTypeRegular(),
        sticker = File(id = id.toInt(), local = LocalFile(), remote = RemoteFile()),
    )

    private companion object {
        const val CHAT = 5L
        val SETTINGS = ThemeSettings(baseTheme = BuiltInThemeClassic)
    }
}
