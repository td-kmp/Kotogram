package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.EmojiStatus
import io.xbot.tdlib.api.UpdateAccentColors
import io.xbot.tdlib.api.UpdateProfileAccentColors
import io.xbot.tdlib.api.UpdateTermsOfService

internal data class AccountDataState(
    val accentColors: UpdateAccentColors? = null,
    val profileAccentColors: UpdateProfileAccentColors? = null,
    val termsOfService: UpdateTermsOfService? = null,
    val defaultEmojiStatusIds: List<Long> = [],
    val themedEmojiStatusIds: List<Long> = [],
    val recentEmojiStatuses: List<EmojiStatus> = [],
) : StoreState()
