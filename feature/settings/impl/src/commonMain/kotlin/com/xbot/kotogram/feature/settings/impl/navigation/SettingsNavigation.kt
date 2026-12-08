package com.xbot.kotogram.feature.settings.impl.navigation

import androidx.navigation3.runtime.EntryProviderScope
import com.xbot.kotogram.core.navigation.NavKey
import com.xbot.kotogram.feature.settings.api.SettingsRoute
import com.xbot.kotogram.feature.settings.impl.screen.SettingsScreen
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass

fun EntryProviderScope<NavKey>.settingsEntries() {
    entry<SettingsRoute> { SettingsScreen() }
}

val settingsNavKeys: SerializersModule = SerializersModule {
    polymorphic(NavKey::class) {
        subclass(SettingsRoute::class)
    }
}
