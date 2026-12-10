package com.xbot.kotogram.core.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import kotlinx.serialization.modules.SerializersModule

// Adapted from nav3-recipes' modular EntryProviderInstaller: a feature's entries, the keys it saves and the links it opens, collected by DI.
interface EntryProviderInstaller {
    val navKeys: SerializersModule

    val deepLinkMatchers: List<DeepLinkMatcher<NavKey, *>>
        get() = []

    fun EntryProviderScope<NavKey>.install()
}
