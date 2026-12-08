package com.xbot.kotogram.core.media.di

import coil3.PlatformContext
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides

// Workaround: the web's TDLib runs in a worker that owns the files, so their bytes come through readFilePart.
internal actual val platformReadsFilePaths: Boolean = false

@ContributesTo(AppScope::class)
@BindingContainer
object PlatformMediaBindings {
    @Provides
    fun platformContext(): PlatformContext = PlatformContext.INSTANCE
}
