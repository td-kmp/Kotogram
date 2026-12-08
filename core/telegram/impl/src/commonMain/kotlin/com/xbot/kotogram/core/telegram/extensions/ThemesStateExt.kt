package com.xbot.kotogram.core.telegram.extensions

import com.xbot.kotogram.core.telegram.store.ThemesState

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
