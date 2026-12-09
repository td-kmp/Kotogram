package com.xbot.kotogram.feature.auth.impl.navigation

import androidx.navigation3.runtime.EntryProviderScope
import com.xbot.kotogram.core.navigation.EntryProviderInstaller
import com.xbot.kotogram.core.navigation.NavKey
import com.xbot.kotogram.feature.auth.api.AuthRoute
import com.xbot.kotogram.feature.auth.impl.screen.auth.AuthScreen
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass

@Inject
@ContributesIntoSet(AppScope::class)
internal class AuthEntryProviderInstaller : EntryProviderInstaller {
    override val navKeys: SerializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(AuthRoute::class)
        }
    }

    override fun EntryProviderScope<NavKey>.install() {
        entry<AuthRoute> { AuthScreen(viewModel = metroViewModel()) }
    }
}
