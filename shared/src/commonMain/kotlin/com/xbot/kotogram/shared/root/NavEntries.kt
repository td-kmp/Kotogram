package com.xbot.kotogram.shared.root

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.entryProvider
import com.xbot.kotogram.core.navigation.EntryProviderInstaller
import com.xbot.kotogram.core.navigation.NavKey
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.serialization.modules.EmptySerializersModule
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.plus

// Adapted from nav3-recipes' modular navigation: one entry provider from every feature's installer in the graph.
@Inject
@SingleIn(AppScope::class)
class NavEntries(
    installers: Set<EntryProviderInstaller>,
) {
    val navKeys: SerializersModule = installers.fold(EmptySerializersModule()) { keys, installer ->
        keys +
            installer.navKeys
    }

    val provider: (NavKey) -> NavEntry<NavKey> = entryProvider {
        installers.forEach { with(it) { install() } }
    }
}
