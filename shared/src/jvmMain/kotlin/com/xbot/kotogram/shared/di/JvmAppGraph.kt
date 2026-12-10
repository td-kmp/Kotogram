@file:OptIn(ExperimentalMetroApi::class)

package com.xbot.kotogram.shared.di

import com.xbot.kotogram.core.telegram.ApplicationBindings
import com.xbot.kotogram.shared.notifications.DesktopNotifications
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.ExperimentalMetroApi
import dev.zacsweers.metro.OnGraphInit
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.createGraphFactory

@DependencyGraph(AppScope::class)
interface JvmAppGraph : AppGraph {
    // Workaround: Metro creates bindings on demand, so the notifications are asked for here to start with the app.
    @OnGraphInit
    fun startNotifications(notifications: DesktopNotifications) = Unit

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(@Provides bindings: ApplicationBindings): JvmAppGraph
    }
}

fun createAppGraph(bindings: ApplicationBindings): JvmAppGraph =
    createGraphFactory<JvmAppGraph.Factory>().create(bindings)
