package com.xbot.kotogram.core.telegram.store

internal data class AccountOptions(
    val myUserId: Long = 0L,
    val repliesBotChatId: Long = 0L,
    val serviceNotificationsChatId: Long = 0L,
    val verificationCodesBotChatId: Long = 0L,
    val animationSearchBotUsername: String = "",
    val isPremium: Boolean = false,
    val suggestedLanguagePackId: String = "",
    val loggedOut: Boolean = false,
    val authenticationToken: String = "",
)
