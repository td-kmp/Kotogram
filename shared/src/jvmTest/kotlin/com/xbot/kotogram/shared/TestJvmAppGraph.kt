package com.xbot.kotogram.shared

import com.xbot.kotogram.core.telegram.ApplicationBindings
import com.xbot.kotogram.core.telegram.account.AppClient
import com.xbot.kotogram.core.telegram.account.InitializationArguments
import com.xbot.kotogram.core.telegram.di.JvmEnvironmentBindings
import com.xbot.kotogram.core.telegram.di.TelegramDataDirectory
import com.xbot.kotogram.shared.di.AppGraph
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import io.xbot.tdlib.api.NetworkType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

@DependencyGraph(AppScope::class, excludes = [JvmEnvironmentBindings::class])
internal interface TestJvmAppGraph : AppGraph {
    val appClient: AppClient

    @Provides
    fun networkTypes(): Flow<NetworkType> = emptyFlow()

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(
            @Provides @TelegramDataDirectory root: String,
            @Provides arguments: InitializationArguments,
            @Provides bindings: ApplicationBindings,
        ): TestJvmAppGraph
    }
}
