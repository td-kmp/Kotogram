package com.xbot.kotogram.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.serialization.NavBackStackSerializer
import androidx.savedstate.compose.serialization.serializers.MutableStateSerializer
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.modules.SerializersModule

// Adapted from AnilibriaRefresh's NavigationState after nav3-recipes' multiple back stacks: a back stack a top-level route, the start route's under the current one.
@Composable
internal fun rememberNavigationState(
    startRoute: TopLevelNavKey,
    topLevelRoutes: Set<TopLevelNavKey>,
    serializersModule: SerializersModule,
): NavigationState {
    val configuration = remember(serializersModule) {
        SavedStateConfiguration { this.serializersModule = serializersModule }
    }
    val topLevelRoute = rememberSerializable(
        startRoute,
        topLevelRoutes,
        serializersModule,
        configuration = configuration,
        serializer = MutableStateSerializer(PolymorphicSerializer(NavKey::class)),
    ) {
        mutableStateOf<NavKey>(startRoute)
    }
    val backStacks = topLevelRoutes.associateWith { key -> rememberNavBackStack(configuration, key) }
    return remember(startRoute, topLevelRoutes, backStacks, topLevelRoute) {
        @Suppress("UNCHECKED_CAST")
        NavigationState(
            startRoute = startRoute,
            topLevelRoute = topLevelRoute as MutableState<TopLevelNavKey>,
            backStacks = backStacks,
        )
    }
}

// Hack: Navigation 3's own rememberNavBackStack serializes its NavKey, whose subclasses the module doesn't register.
@Composable
private fun rememberNavBackStack(
    configuration: SavedStateConfiguration,
    vararg elements: NavKey,
): NavBackStack<NavKey> = rememberSerializable(
    configuration = configuration,
    serializer = NavBackStackSerializer(PolymorphicSerializer(NavKey::class)),
) {
    NavBackStack(*elements)
}

class NavigationState internal constructor(
    val startRoute: TopLevelNavKey,
    topLevelRoute: MutableState<TopLevelNavKey>,
    val backStacks: Map<TopLevelNavKey, NavBackStack<NavKey>>,
) {
    var topLevelRoute: TopLevelNavKey by topLevelRoute

    val topLevelRoutesInUse: List<TopLevelNavKey>
        get() = if (topLevelRoute == startRoute) [startRoute] else [startRoute, topLevelRoute]
}
