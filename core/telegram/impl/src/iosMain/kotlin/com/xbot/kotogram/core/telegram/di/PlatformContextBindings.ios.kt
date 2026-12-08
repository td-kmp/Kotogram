package com.xbot.kotogram.core.telegram.di

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides

@ContributesTo(AppScope::class)
@BindingContainer
object PlatformContextBindings {
    @Provides
    fun platformContext(): PlatformContext = PlatformContext.INSTANCE
}
