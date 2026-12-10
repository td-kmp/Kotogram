package com.xbot.kotogram.shared.di

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import com.xbot.kotogram.core.navigation.NavKey
import com.xbot.kotogram.shared.LocalAppGraph
import com.xbot.kotogram.shared.extensions.deepLinkMatchers
import com.xbot.kotogram.shared.extensions.entryProvider
import com.xbot.kotogram.shared.extensions.navSerializersModule
import kotlinx.serialization.modules.SerializersModule

// Adapted from AnilibriaRefresh's KoinNavigation and Koin's koinEntryProvider: what the features' installers give, built once a graph.
@Composable
internal fun rememberEntryProvider(graph: AppGraph = LocalAppGraph.current): (NavKey) -> NavEntry<NavKey> =
    remember(graph) { graph.entryProvider() }

@Composable
internal fun rememberNavSerializersModule(graph: AppGraph = LocalAppGraph.current): SerializersModule =
    remember(graph) { graph.navSerializersModule() }

@Composable
internal fun rememberDeepLinkMatchers(graph: AppGraph = LocalAppGraph.current): List<DeepLinkMatcher<NavKey, *>> =
    remember(graph) { graph.deepLinkMatchers() }
