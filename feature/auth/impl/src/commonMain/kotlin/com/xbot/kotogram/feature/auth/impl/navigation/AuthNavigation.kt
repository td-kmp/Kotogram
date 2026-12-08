package com.xbot.kotogram.feature.auth.impl.navigation

import androidx.navigation3.runtime.EntryProviderScope
import com.xbot.kotogram.core.navigation.NavKey
import com.xbot.kotogram.feature.auth.api.AuthRoute
import com.xbot.kotogram.feature.auth.impl.screen.auth.AuthScreen
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass

fun EntryProviderScope<NavKey>.authEntries() {
    entry<AuthRoute> { AuthScreen(viewModel = metroViewModel()) }
}

val authNavKeys: SerializersModule = SerializersModule {
    polymorphic(NavKey::class) {
        subclass(AuthRoute::class)
    }
}
