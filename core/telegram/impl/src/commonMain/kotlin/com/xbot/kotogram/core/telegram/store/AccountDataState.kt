package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.ChatPhoto
import io.xbot.tdlib.api.ChatPhotos
import io.xbot.tdlib.api.EmojiStatus
import io.xbot.tdlib.api.UpdateAccentColors
import io.xbot.tdlib.api.UpdateProfileAccentColors
import io.xbot.tdlib.api.UpdateTermsOfService
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

internal data class AccountDataState(
    val accentColors: UpdateAccentColors? = null,
    val profileAccentColors: UpdateProfileAccentColors? = null,
    val termsOfService: UpdateTermsOfService? = null,
    val defaultEmojiStatusIds: List<Long> = [],
    val themedEmojiStatusIds: List<Long> = [],
    val recentEmojiStatuses: List<EmojiStatus> = [],
    val profilePhotos: PersistentMap<Long, ListSlot<ChatPhoto, ChatPhotos>> = persistentMapOf(),
) : StoreState()
