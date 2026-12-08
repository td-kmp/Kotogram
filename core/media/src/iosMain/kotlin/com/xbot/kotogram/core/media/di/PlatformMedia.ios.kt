package com.xbot.kotogram.core.media.di

import coil3.PlatformContext
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides

internal actual val platformReadsFilePaths: Boolean = true

@ContributesTo(AppScope::class)
@BindingContainer
object PlatformMediaBindings {
    @Provides
    fun platformContext(): PlatformContext = PlatformContext.INSTANCE
}
