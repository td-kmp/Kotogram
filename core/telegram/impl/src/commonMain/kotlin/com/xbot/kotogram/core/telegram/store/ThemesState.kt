package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.themes.DefaultBackgrounds
import io.xbot.tdlib.api.Background
import io.xbot.tdlib.api.EmojiChatTheme
import io.xbot.tdlib.api.GiftChatTheme
import io.xbot.tdlib.api.GiftChatThemes
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

internal data class ThemesState(
    val emojiChatThemes: List<EmojiChatTheme> = [],
    val defaultBackgrounds: DefaultBackgrounds = DefaultBackgrounds(),
    val installedBackgrounds: PersistentMap<Boolean, List<Background>> = persistentMapOf(),
    val giftChatThemes: PersistentMap<Unit, ListSlot<GiftChatTheme, GiftChatThemes>> = persistentMapOf(),
) : StoreState()
