package com.xbot.kotogram.core.telegram.store

internal data class ChatThemeSet(
    val chatId: Long,
    val giftName: String?,
) : AccountAction
