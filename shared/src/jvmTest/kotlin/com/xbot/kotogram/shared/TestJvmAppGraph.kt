package com.xbot.kotogram.shared

import com.xbot.kotogram.core.telegram.ApplicationBindings
import com.xbot.kotogram.core.telegram.account.AppClient
import com.xbot.kotogram.core.telegram.account.InitializationArguments
import com.xbot.kotogram.core.telegram.di.EnvironmentBindings
import com.xbot.kotogram.core.telegram.di.TelegramDataDirectory
import com.xbot.kotogram.core.telegram.network.NetworkTypeManager
import com.xbot.kotogram.shared.di.AppGraph
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope

@DependencyGraph(AppScope::class, excludes = [EnvironmentBindings::class])
internal interface TestJvmAppGraph : AppGraph {
    val appClient: AppClient

    @Provides
    @SingleIn(AppScope::class)
    fun networkTypeManager(@ForScope(AppScope::class) appScope: CoroutineScope): NetworkTypeManager =
        NetworkTypeManager(appScope, null)

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(
            @Provides @TelegramDataDirectory root: String,
            @Provides arguments: InitializationArguments,
            @Provides bindings: ApplicationBindings,
        ): TestJvmAppGraph
    }
}
