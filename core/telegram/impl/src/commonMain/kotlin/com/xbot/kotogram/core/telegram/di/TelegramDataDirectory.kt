package com.xbot.kotogram.core.telegram.di

import org.koin.core.qualifier.Qualifier
import org.koin.core.qualifier.named

val TelegramDataDirectory: Qualifier = named("telegramDataDirectory")
