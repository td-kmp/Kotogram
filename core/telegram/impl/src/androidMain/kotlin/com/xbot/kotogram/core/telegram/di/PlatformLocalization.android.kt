package com.xbot.kotogram.core.telegram.di

import android.os.Build
import com.xbot.kotogram.core.telegram.localization.AndroidPlatformLanguage
import com.xbot.kotogram.core.telegram.localization.PlatformLanguage

internal actual fun platformLanguage(context: PlatformContext): PlatformLanguage? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) AndroidPlatformLanguage(context) else null
