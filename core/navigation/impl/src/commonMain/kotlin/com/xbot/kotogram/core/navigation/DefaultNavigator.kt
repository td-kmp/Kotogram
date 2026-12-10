package com.xbot.kotogram.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.serialization.modules.SerializersModule

@Composable
fun rememberNavigator(
    startRoute: TopLevelNavKey,
    topLevelRoutes: Set<TopLevelNavKey>,
    serializersModule: SerializersModule,
): Navigator {
    val state = rememberNavigationState(startRoute, topLevelRoutes, serializersModule)
    return remember(state) { DefaultNavigator(state) }
}

// Adapted from AnilibriaRefresh's AnilibertyNavigator: a top-level route selects its stack, another key goes on the current one, and back leaves a stack's root for the start route.
internal class DefaultNavigator(
    private val state: NavigationState,
) : Navigator {
    override val backStack: List<NavKey>
        get() = state.topLevelRoutesInUse.flatMap { state.backStacks[it].orEmpty() }

    override val currentDestination: NavKey?
        get() = state.backStacks[state.topLevelRoute]?.lastOrNull()

    override val currentTopLevelDestination: TopLevelNavKey
        get() = state.topLevelRoute

    override fun navigate(key: NavKey) {
        when (key) {
            is TopLevelNavKey -> state.topLevelRoute = key
            else -> state.backStacks[state.topLevelRoute]?.add(key)
        }
    }

    override fun navigateBack() {
        val stack = checkNotNull(state.backStacks[state.topLevelRoute]) { "No stack for ${state.topLevelRoute}" }
        val current = stack.lastOrNull() ?: return
        when {
            current != state.topLevelRoute -> stack.removeLastOrNull()
            state.topLevelRoute != state.startRoute -> state.topLevelRoute = state.startRoute
        }
    }
}
