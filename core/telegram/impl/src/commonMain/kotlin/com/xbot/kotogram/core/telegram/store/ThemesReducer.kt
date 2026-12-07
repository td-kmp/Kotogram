package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateDefaultBackground
import io.xbot.tdlib.api.UpdateEmojiChatThemes
import kotlinx.collections.immutable.toPersistentMap

internal val ThemesReducer = reducer(AccountState::themes, { copy(themes = it) }) {
    on<UpdateEmojiChatThemes> { copy(emojiChatThemes = it.chatThemes) }

    on<UpdateDefaultBackground> { update ->
        val defaults = defaultBackgrounds
        copy(
            defaultBackgrounds = if (update.forDarkTheme) {
                defaults.copy(dark = update.background)
            } else {
                defaults.copy(light = update.background)
            },
        )
    }

    on<ThemesAction.InstalledBackgroundsLoaded> {
        copy(installedBackgrounds = installedBackgrounds.putting(it.forDarkTheme, it.backgrounds))
    }
    on<ThemesAction.InstalledBackgroundRemoved> { removed ->
        copy(
            installedBackgrounds = installedBackgrounds.mapValues { entry ->
                entry.value.filter {
                    it.id !=
                        removed.backgroundId
                }
            }
                .toPersistentMap(),
        )
    }
}
