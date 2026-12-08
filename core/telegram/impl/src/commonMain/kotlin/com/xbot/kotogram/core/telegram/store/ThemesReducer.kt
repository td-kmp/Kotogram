package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.extensions.editing
import com.xbot.kotogram.core.telegram.extensions.editingList
import com.xbot.kotogram.core.telegram.extensions.replacingAll
import io.xbot.tdlib.api.Background
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateDefaultBackground
import io.xbot.tdlib.api.UpdateEmojiChatThemes
import kotlinx.collections.immutable.toPersistentMap

internal fun AccountState.reduceThemes(update: Update): AccountState {
    val reduced = themes.reduce(update)
    return if (reduced === themes) this else copy(themes = reduced)
}

private fun ThemesState.reduce(update: Update): ThemesState = when (update) {
    is UpdateEmojiChatThemes -> update.let { copy(emojiChatThemes = it.chatThemes) }

    is UpdateDefaultBackground -> {
        val defaults = defaultBackgrounds
        copy(
            defaultBackgrounds = if (update.forDarkTheme) {
                defaults.copy(dark = update.background)
            } else {
                defaults.copy(light = update.background)
            },
        )
    }

    else -> this
}

internal fun ThemesState.removingInstalledBackground(backgroundId: Long): ThemesState = copy(
    installedBackgrounds = installedBackgrounds.mapValues { entry ->
        entry.value.filter {
            it.id !=
                backgroundId
        }
    }
        .toPersistentMap(),
)

internal fun ThemesState.withInstalledBackgrounds(
    forDarkTheme: Boolean,
    backgrounds: List<Background>,
): ThemesState = copy(installedBackgrounds = installedBackgrounds.putting(forDarkTheme, backgrounds))

// Adapted from TelegramCore's _internal_setChatTheme: a gift's theme belongs to one chat at a time.
internal fun ThemesState.settingGiftTheme(
    chatId: Long,
    giftName: String?,
): ThemesState {
    val edited = giftChatThemes.editing { _, slot ->
        slot.editingList {
            replacingAll { theme ->
                val usedThemeChatId = when {
                    theme.gift.name == giftName -> chatId
                    theme.gift.usedThemeChatId == chatId -> 0
                    else -> return@replacingAll theme
                }
                theme.copy(gift = theme.gift.copy(usedThemeChatId = usedThemeChatId))
            }
        }
    }
    return if (edited === giftChatThemes) this else copy(giftChatThemes = edited)
}
