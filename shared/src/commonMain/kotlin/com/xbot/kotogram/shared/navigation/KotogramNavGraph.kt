package com.xbot.kotogram.shared.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import com.xbot.kotogram.core.designsystem.animation.rememberNavTransitions
import com.xbot.kotogram.core.designsystem.component.NavigationBar
import com.xbot.kotogram.core.designsystem.component.NavigationBarHost
import com.xbot.kotogram.core.designsystem.component.NavigationBarLayout
import com.xbot.kotogram.core.designsystem.component.NavigationBarSearch
import com.xbot.kotogram.core.navigation.DeepLinkListener
import com.xbot.kotogram.core.navigation.LocalNavigator
import com.xbot.kotogram.core.navigation.NavKey
import com.xbot.kotogram.core.navigation.Navigator
import com.xbot.kotogram.core.navigation.TopLevelNavKey
import com.xbot.kotogram.core.navigation.rememberNavigator
import com.xbot.kotogram.core.navigation.rememberSharedViewModelStoreNavEntryDecorator
import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.searchfield_search
import com.xbot.kotogram.core.resources.stringResource
import com.xbot.kotogram.core.telegram.peers.ChatFolders
import com.xbot.kotogram.feature.auth.api.AuthRoute
import com.xbot.kotogram.feature.chats.api.ChatSearchRoute
import com.xbot.kotogram.feature.chats.api.ChatsRoute
import com.xbot.kotogram.shared.di.rememberDeepLinkMatchers
import com.xbot.kotogram.shared.di.rememberEntryProvider
import com.xbot.kotogram.shared.di.rememberNavSerializersModule

@Composable
internal fun KotogramNavGraph(chatFolders: ChatFolders?) {
    val navigator = rememberNavigator(
        startRoute = ChatsRoute,
        topLevelRoutes = TopLevelRoutes,
        serializersModule = rememberNavSerializersModule(),
    )
    val search = rememberChatSearch(navigator)
    val entryProvider = rememberEntryProvider()

    DeepLinkListener(
        matchers = rememberDeepLinkMatchers(),
        onDeepLink = navigator::navigate
    )

    CompositionLocalProvider(LocalNavigator provides navigator) {
        NavigationBarHost(
            bar = {
                NavigationBar(
                    items = navigationBarItems(chatFolders),
                    selected = navigator.currentTopLevelDestination,
                    onSelect = { key -> navigator.navigate(key as TopLevelNavKey) },
                    search = search,
                )
            },
        ) {
            TabsNavDisplay(
                navigator = navigator,
                entryProvider = entryProvider,
            )
        }
    }
}

@Composable
internal fun SignInNavGraph() {
    NavDisplay(
        backStack = SignInBackStack,
        entryDecorators = [
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ],
        entryProvider = rememberEntryProvider(),
    )
}

@Composable
private fun rememberChatSearch(navigator: Navigator): NavigationBarSearch {
    val query = rememberTextFieldState()
    val placeholder = stringResource(Res.string.searchfield_search)
    val searching = navigator.currentTopLevelDestination == ChatSearchRoute
    LaunchedEffect(searching) {
        if (!searching) query.clearText()
    }
    return remember(query, placeholder) { NavigationBarSearch(ChatSearchRoute, query, placeholder) }
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
private fun TabsNavDisplay(
    navigator: Navigator,
    entryProvider: (NavKey) -> NavEntry<NavKey>,
) {
    val directive = calculatePaneScaffoldDirective(currentWindowAdaptiveInfoV2())
        .copy(horizontalPartitionSpacerSize = 0.dp, verticalPartitionSpacerSize = 0.dp)
    val listDetail = rememberListDetailSceneStrategy<NavKey>(directive = directive)
    val transitions = rememberNavTransitions<Scene<NavKey>>()
    val entries = remember(entryProvider) { tabRoots(entryProvider) }
    // Workaround: an entry moved out of Material's pane scaffold, a LookaheadScope, into no LookaheadScope throws on its next alignment line read (Compose UI 1.13: the node keeps its coordinators' lookahead delegates).
    SharedTransitionLayout {
        NavDisplay(
            backStack = navigator.backStack,
            // Hack: Surface makes its content fill it, and a transition clips a screen by making it smaller.
            modifier = Modifier.wrapContentSize(Alignment.TopStart),
            onBack = navigator::navigateBack,
            entryDecorators = [
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberSharedViewModelStoreNavEntryDecorator(),
            ],
            sceneStrategies = [listDetail],
            sharedTransitionScope = this,
            transitionSpec = { transitions.push(this) },
            popTransitionSpec = { transitions.pop(this) },
            predictivePopTransitionSpec = { edge -> transitions.predictivePop(this, edge) },
            entryProvider = entries,
        )
    }
}

// Hack: Navigation 3's entry decorators see no key, so the provider gives a tab's root its bar and a fade for a switch of tabs.
private fun tabRoots(entryProvider: (NavKey) -> NavEntry<NavKey>): (NavKey) -> NavEntry<NavKey> = { key ->
    val entry = entryProvider(key)
    if (key is TopLevelNavKey) {
        NavEntry(key, entry.contentKey, entry.metadata + TabTransitions) { TabRoot(entry) }
    } else {
        entry
    }
}

@Composable
private fun TabRoot(entry: NavEntry<NavKey>) {
    val shown = LocalNavAnimatedContentScope.current.transition.targetState == EnterExitState.Visible
    NavigationBarLayout(visible = shown) { entry.Content() }
}

private val TabTransition: ContentTransform = fadeIn(tween(TAB_MILLIS)) togetherWith fadeOut(tween(TAB_MILLIS))

private val TabTransitions: Map<String, Any> =
    NavDisplay.transitionSpec { TabTransition } +
        NavDisplay.popTransitionSpec { TabTransition } +
        NavDisplay.predictivePopTransitionSpec { TabTransition }

private val SignInBackStack: List<NavKey> = [AuthRoute]

private const val TAB_MILLIS = 150
