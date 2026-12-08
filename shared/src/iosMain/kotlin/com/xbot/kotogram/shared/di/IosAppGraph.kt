@file:OptIn(ExperimentalMetroApi::class)

package com.xbot.kotogram.shared.di

import com.xbot.kotogram.core.telegram.ApplicationBindings
import com.xbot.kotogram.shared.background.IosBackgroundTasks
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.ExperimentalMetroApi
import dev.zacsweers.metro.OnGraphInit
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.createGraphFactory

@DependencyGraph(AppScope::class)
interface IosAppGraph : AppGraph {
    // Workaround: Metro creates bindings on demand, so the background tasks are asked for here to start with the app.
    @OnGraphInit
    fun startBackgroundTasks(tasks: IosBackgroundTasks) = Unit

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(@Provides bindings: ApplicationBindings): IosAppGraph
    }
}

fun createAppGraph(bindings: ApplicationBindings): IosAppGraph =
    createGraphFactory<IosAppGraph.Factory>().create(bindings)
