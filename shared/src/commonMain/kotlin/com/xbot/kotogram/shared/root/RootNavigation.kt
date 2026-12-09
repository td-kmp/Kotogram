package com.xbot.kotogram.shared.root

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.xbot.kotogram.core.designsystem.component.LocalImageLoader
import com.xbot.kotogram.core.navigation.DefaultNavigator
import com.xbot.kotogram.core.navigation.NavKey
import com.xbot.kotogram.core.navigation.NavigationSuiteDisplay
import com.xbot.kotogram.core.navigation.rememberNavigationState
import com.xbot.kotogram.core.navigation.rememberSharedViewModelStoreNavEntryDecorator
import com.xbot.kotogram.core.resources.ProvideLocalization
import com.xbot.kotogram.core.telegram.di.AccountGraph
import com.xbot.kotogram.feature.auth.api.AuthRoute
import com.xbot.kotogram.feature.chats.api.ChatListRoute
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.metroViewModel

// Adapted from Bitwarden's RootNavScreen: the root back stack is the state's routes, replaced when the state changes.
@Composable
internal fun RootNavigation(
    state: RootNavState.Ready,
    navEntries: NavEntries,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ProvideLocalization(state.localization) {
        NavDisplay(
            backStack = state.routes,
            modifier = modifier.fillMaxSize(),
            onBack = onBack,
            entryDecorators = [
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ],
            transitionSpec = { RootTransition },
            popTransitionSpec = { RootTransition },
            predictivePopTransitionSpec = { RootTransition },
            entryProvider = entryProvider {
                entry<RootRoute.Authorized>(clazzContentKey = { "authorized-${it.account.id.value}" }) { route ->
                    AccountContent(route.account.graph, navEntries, root = ChatListRoute())
                }
                entry<RootRoute.Unauthorized>(clazzContentKey = { "unauthorized-${it.graph.id.value}" }) { route ->
                    AccountContent(route.graph, navEntries, root = AuthRoute)
                }
            },
        )
    }
}

@Composable
private fun AccountContent(
    graph: AccountGraph,
    navEntries: NavEntries,
    root: NavKey,
) {
    CompositionLocalProvider(LocalMetroViewModelFactory provides graph.metroViewModelFactory) {
        AccountShell { shell -> AccountNavigation(shell, navEntries, root) }
    }
}

@Composable
private fun AccountShell(
    shell: AccountShellViewModel = metroViewModel(),
    content: @Composable (shell: AccountShellViewModel) -> Unit,
) {
    CompositionLocalProvider(LocalImageLoader provides shell.imageLoader) {
        Surface(Modifier.fillMaxSize()) { content(shell) }
    }
}

@Composable
private fun AccountNavigation(
    shell: AccountShellViewModel,
    navEntries: NavEntries,
    root: NavKey,
) {
    val state = rememberNavigationState(startRoute = root, serializersModule = navEntries.navKeys)
    val navigator = remember(state) { DefaultNavigator(state) }
    val chatFolders by shell.chatFolders.collectAsStateWithLifecycle()
    NavigationSuiteDisplay(
        state = state,
        navigator = navigator,
        items = topLevelNavItems(chatFolders),
        searchItem = searchNavItem(),
        entryProvider = navEntries.provider,
        entryDecorators = {
            [
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberSharedViewModelStoreNavEntryDecorator(),
            ]
        },
    )
}

private val RootTransition: ContentTransform = fadeIn() togetherWith fadeOut()
