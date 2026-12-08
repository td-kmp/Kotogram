@file:OptIn(ExperimentalMetroApi::class)

package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.TdlibInstance
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.CloseableGraph
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.ExperimentalMetroApi
import dev.zacsweers.metro.GraphExtension
import dev.zacsweers.metro.Provides
import dev.zacsweers.metrox.viewmodel.ViewModelGraph

@GraphExtension(AccountScope::class)
interface AccountGraph :
    CloseableGraph,
    ViewModelGraph {
    @ContributesTo(AppScope::class)
    @GraphExtension.Factory
    fun interface Factory {
        fun create(@Provides instance: TdlibInstance): AccountGraph
    }
}
