package com.xbot.kotogram.core.telegram.di

import android.os.Build
import com.xbot.kotogram.core.telegram.localization.AndroidPlatformLanguage
import com.xbot.kotogram.core.telegram.localization.PlatformLanguage
import org.koin.android.ext.koin.androidContext
import org.koin.core.scope.Scope

internal actual fun Scope.platformLanguage(): PlatformLanguage? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) AndroidPlatformLanguage(androidContext()) else null
