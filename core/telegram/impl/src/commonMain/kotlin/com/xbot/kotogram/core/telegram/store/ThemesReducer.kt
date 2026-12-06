package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateDefaultBackground
import io.xbot.tdlib.api.UpdateEmojiChatThemes

internal object ThemesReducer {
    fun reduce(
        state: AccountState,
        update: Update,
    ): AccountState {
        val themes = state.themes
        val reduced = when (update) {
            is UpdateEmojiChatThemes -> themes.copy(emojiChatThemes = update.chatThemes)

            is UpdateDefaultBackground -> {
                val defaults = themes.defaultBackgrounds
                themes.copy(
                    defaultBackgrounds = if (update.forDarkTheme) {
                        defaults.copy(dark = update.background)
                    } else {
                        defaults.copy(light = update.background)
                    },
                )
            }

            else -> return state
        }
        return state.copy(themes = reduced)
    }
}
