@file:OptIn(ExperimentalMetroApi::class)

package com.xbot.kotogram.shared.di

import android.content.Context
import com.xbot.kotogram.core.telegram.ApplicationBindings
import com.xbot.kotogram.core.telegram.network.SharedWakeupManager
import com.xbot.kotogram.shared.background.AndroidBackgroundTasks
import com.xbot.kotogram.shared.background.BackgroundNotifications
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.ExperimentalMetroApi
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.OnGraphInit
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.createGraphFactory
import kotlinx.coroutines.CoroutineScope

@DependencyGraph(AppScope::class)
interface AndroidAppGraph : AppGraph {
    val sharedWakeupManager: SharedWakeupManager
    val backgroundNotifications: BackgroundNotifications

    @ForScope(AppScope::class)
    val appScope: CoroutineScope

    // Workaround: Metro creates bindings on demand, so the background tasks are asked for here to start with the app.
    @OnGraphInit
    fun startBackgroundTasks(tasks: AndroidBackgroundTasks) = Unit

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(
            @Provides context: Context,
            @Provides bindings: ApplicationBindings,
        ): AndroidAppGraph
    }
}

fun createAppGraph(
    context: Context,
    bindings: ApplicationBindings,
): AndroidAppGraph = createGraphFactory<AndroidAppGraph.Factory>().create(context, bindings)
