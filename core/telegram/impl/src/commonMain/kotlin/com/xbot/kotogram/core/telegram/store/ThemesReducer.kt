package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateDefaultBackground
import io.xbot.tdlib.api.UpdateEmojiChatThemes
import kotlinx.collections.immutable.toPersistentMap

internal fun AccountState.reduceThemes(action: Any): AccountState {
    val reduced = themes.reduce(action)
    return if (reduced === themes) this else copy(themes = reduced)
}

private fun ThemesState.reduce(action: Any): ThemesState = when (action) {
    is UpdateEmojiChatThemes -> action.let { copy(emojiChatThemes = it.chatThemes) }

    is UpdateDefaultBackground -> action.let { update ->
        val defaults = defaultBackgrounds
        copy(
            defaultBackgrounds = if (update.forDarkTheme) {
                defaults.copy(dark = update.background)
            } else {
                defaults.copy(light = update.background)
            },
        )
    }

    is ThemesAction.InstalledBackgroundsLoaded -> action.let {
        copy(installedBackgrounds = installedBackgrounds.putting(it.forDarkTheme, it.backgrounds))
    }

    is ThemesAction.InstalledBackgroundRemoved -> action.let { removed ->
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

    else -> this
}
