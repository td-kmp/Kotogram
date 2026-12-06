package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.themes.DefaultBackgrounds
import io.xbot.tdlib.api.Background
import io.xbot.tdlib.api.EmojiChatTheme
import io.xbot.tdlib.api.GiftChatThemes
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

internal class ThemesState(
    val emojiChatThemes: List<EmojiChatTheme> = [],
    val defaultBackgrounds: DefaultBackgrounds = DefaultBackgrounds(),
    val installedBackgrounds: PersistentMap<Boolean, List<Background>> = persistentMapOf(),
    val giftChatThemes: PersistentMap<Unit, GiftChatThemes> = persistentMapOf(),
) {
    fun copy(
        emojiChatThemes: List<EmojiChatTheme> = this.emojiChatThemes,
        defaultBackgrounds: DefaultBackgrounds = this.defaultBackgrounds,
        installedBackgrounds: PersistentMap<Boolean, List<Background>> = this.installedBackgrounds,
        giftChatThemes: PersistentMap<Unit, GiftChatThemes> = this.giftChatThemes,
    ) = ThemesState(emojiChatThemes, defaultBackgrounds, installedBackgrounds, giftChatThemes)
}
