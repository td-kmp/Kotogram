package com.xbot.kotogram.core.media.di

import coil3.PlatformContext
import coil3.memory.MemoryCache
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

@ContributesTo(AppScope::class)
@BindingContainer
object MediaBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun memoryCache(context: PlatformContext): MemoryCache = MemoryCache.Builder().maxSizePercent(context).build()
}
