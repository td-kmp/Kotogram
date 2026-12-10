package com.xbot.kotogram.shared.extensions

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.entryProvider
import com.xbot.kotogram.core.navigation.NavKey
import com.xbot.kotogram.shared.di.AppGraph
import kotlinx.serialization.modules.EmptySerializersModule
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.plus

// Adapted from Koin's Scope.getEntryProvider: one entry provider from every feature's installer in the graph.
internal fun AppGraph.entryProvider(): (NavKey) -> NavEntry<NavKey> {
    val installers = entryProviderInstallers
    return entryProvider { installers.forEach { with(it) { install() } } }
}

internal fun AppGraph.navSerializersModule(): SerializersModule =
    entryProviderInstallers.fold(EmptySerializersModule()) { keys, installer -> keys + installer.navKeys }

internal fun AppGraph.deepLinkMatchers(): List<DeepLinkMatcher<NavKey, *>> =
    entryProviderInstallers.flatMap { it.deepLinkMatchers }
