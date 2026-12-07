package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateDefaultBackground
import io.xbot.tdlib.api.UpdateEmojiChatThemes

internal object ThemesReducer : SliceReducer<ThemesState>(
    AccountState::themes,
    { state, themes -> state.copy(themes = themes) },
) {
    override fun reduce(
        slice: ThemesState,
        update: Update,
    ): ThemesState = when (update) {
        is UpdateEmojiChatThemes -> slice.copy(emojiChatThemes = update.chatThemes)

        is UpdateDefaultBackground -> {
            val defaults = slice.defaultBackgrounds
            slice.copy(
                defaultBackgrounds = if (update.forDarkTheme) {
                    defaults.copy(dark = update.background)
                } else {
                    defaults.copy(light = update.background)
                },
            )
        }

        else -> slice
    }
}
