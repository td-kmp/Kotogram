package com.xbot.kotogram.core.telegram.di

import android.content.Context
import android.os.Build
import com.xbot.kotogram.core.telegram.localization.AndroidPlatformLanguage
import com.xbot.kotogram.core.telegram.localization.PlatformLanguage
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import okio.FileSystem

@ContributesTo(AppScope::class)
@BindingContainer
object AndroidTelegramBindings {
    @Provides
    fun fileSystem(): FileSystem = FileSystem.SYSTEM

    @Provides
    fun platformLanguage(context: Context): PlatformLanguage? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) AndroidPlatformLanguage(context) else null
}
