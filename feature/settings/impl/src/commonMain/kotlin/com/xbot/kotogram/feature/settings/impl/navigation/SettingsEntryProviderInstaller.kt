package com.xbot.kotogram.feature.settings.impl.navigation

import androidx.navigation3.runtime.EntryProviderScope
import com.xbot.kotogram.core.navigation.EntryProviderInstaller
import com.xbot.kotogram.core.navigation.NavKey
import com.xbot.kotogram.feature.settings.api.SettingsRoute
import com.xbot.kotogram.feature.settings.impl.screen.SettingsScreen
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass

@Inject
@ContributesIntoSet(AppScope::class)
internal class SettingsEntryProviderInstaller : EntryProviderInstaller {
    override val navKeys: SerializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(SettingsRoute::class)
        }
    }

    override fun EntryProviderScope<NavKey>.install() {
        entry<SettingsRoute> { SettingsScreen() }
    }
}
