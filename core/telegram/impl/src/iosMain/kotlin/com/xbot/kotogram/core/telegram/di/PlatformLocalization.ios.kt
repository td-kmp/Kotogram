package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.localization.IosPlatformLanguage
import com.xbot.kotogram.core.telegram.localization.PlatformLanguage
import org.koin.core.scope.Scope

internal actual fun Scope.platformLanguage(): PlatformLanguage? = IosPlatformLanguage()
