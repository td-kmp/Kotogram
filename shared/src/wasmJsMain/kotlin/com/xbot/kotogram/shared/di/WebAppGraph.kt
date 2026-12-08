package com.xbot.kotogram.shared.di

import com.xbot.kotogram.core.telegram.ApplicationBindings
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.createGraphFactory

@DependencyGraph(AppScope::class)
interface WebAppGraph : AppGraph {
    @DependencyGraph.Factory
    fun interface Factory {
        fun create(@Provides bindings: ApplicationBindings): WebAppGraph
    }
}

fun createAppGraph(bindings: ApplicationBindings): WebAppGraph =
    createGraphFactory<WebAppGraph.Factory>().create(bindings)
