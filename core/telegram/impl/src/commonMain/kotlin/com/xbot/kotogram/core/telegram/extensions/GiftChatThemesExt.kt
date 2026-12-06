package com.xbot.kotogram.core.telegram.extensions

import io.xbot.tdlib.api.GiftChatThemes

internal fun GiftChatThemes.appending(next: GiftChatThemes): GiftChatThemes {
    val known = themes.mapTo(HashSet()) { it.gift.id }
    return next.copy(themes = themes + next.themes.filter { it.gift.id !in known })
}

// Adapted from TelegramCore's _internal_setChatTheme: a gift's theme belongs to one chat, a chat has one theme.
internal fun GiftChatThemes.settingTheme(
    chatId: Long,
    giftName: String?,
): GiftChatThemes = copy(
    themes = themes.map { theme ->
        when {
            theme.gift.name == giftName -> theme.copy(gift = theme.gift.copy(usedThemeChatId = chatId))
            theme.gift.usedThemeChatId == chatId -> theme.copy(gift = theme.gift.copy(usedThemeChatId = 0))
            else -> theme
        }
    },
)
