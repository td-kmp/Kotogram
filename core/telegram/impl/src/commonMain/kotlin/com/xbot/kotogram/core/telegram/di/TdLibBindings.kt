package com.xbot.kotogram.core.telegram.di

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.TdLib

@ContributesTo(AppScope::class)
@BindingContainer
object TdLibBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun tdLib(): TdLib = platformTdLib()
}
