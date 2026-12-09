package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.TelegramApiConfig
import dev.zacsweers.metro.Qualifier

@Qualifier
annotation class TelegramDataDirectory

internal val accountsDirectoryName: String
    get() = if (TelegramApiConfig.USE_TEST_DC) "accounts-test" else "accounts"
