package com.xbot.kotogram.core.navigation

import androidx.navigation3.runtime.EntryProviderScope
import kotlinx.serialization.modules.SerializersModule

// Adapted from nav3-recipes' modular EntryProviderInstaller: a feature's entries and the keys it saves, collected by DI.
interface EntryProviderInstaller {
    val navKeys: SerializersModule

    fun EntryProviderScope<NavKey>.install()
}
