package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.localization.PlatformLanguage

internal expect fun platformLanguage(context: PlatformContext): PlatformLanguage?
