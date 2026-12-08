package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.localization.IosPlatformLanguage
import com.xbot.kotogram.core.telegram.localization.PlatformLanguage

internal actual fun platformLanguage(context: PlatformContext): PlatformLanguage? = IosPlatformLanguage()
