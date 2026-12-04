package com.xbot.kotogram.core.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.scene.NavigationBackHandler
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.rememberNavigationEventState
import androidx.navigation3.scene.rememberSceneState
import androidx.navigation3.ui.NavDisplay
import com.xbot.kotogram.core.designsystem.animation.rememberNavTransitions
import com.xbot.kotogram.core.designsystem.component.NavigationSuiteBar
import com.xbot.kotogram.core.designsystem.component.NavigationSuiteBarLayout
import com.xbot.kotogram.core.designsystem.component.NavigationSuiteDestination
import com.xbot.kotogram.core.designsystem.component.NavigationSuiteItem
import com.xbot.kotogram.core.designsystem.component.NavigationSuiteScaffold
import com.xbot.kotogram.core.designsystem.component.NavigationSuiteSearch
import com.xbot.kotogram.core.designsystem.component.NavigationSuiteType
import com.xbot.kotogram.core.designsystem.component.currentNavigationSuiteType
import com.xbot.kotogram.core.designsystem.component.returnsToStartTab
import kotlin.reflect.KClass

@Composable
fun NavigationSuiteDisplay(
    state: NavigationState,
    navigator: DefaultNavigator,
    destinations: List<NavigationSuiteDestination>,
    entryProvider: (NavKey) -> NavEntry<NavKey>,
    entryDecorators: @Composable () -> List<NavEntryDecorator<NavKey>>,
    placeholder: @Composable () -> Unit,
    visible: Boolean = true,
) {
    val type = currentNavigationSuiteType()
    SideEffect { state.returnsToStartTab = type.returnsToStartTab }
    val entries = state.rememberEntries(entryProvider, entryDecorators)
    CompositionLocalProvider(LocalNavigator provides navigator) {
        SharedTransitionLayout {
            if (navigator.currentTopLevel == null) {
                Scenes(entries, navigator, suite = null, placeholder = placeholder)
            } else {
                val suite = rememberSuite(type, state, destinations)
                NavigationSuiteScaffold(
                    type = type,
                    items = suite.items,
                    selected = navigator.currentTopLevel,
                    onSelect = { key -> navigator.selectTab(key as TopLevelNavKey) },
                    onSelectChild = { key -> navigator.navigate(key as NavKey) },
                    search = suite.search,
                    atRoot = state.currentStack.size == 1,
                    visible = visible,
                ) {
                    Scenes(entries, navigator, suite, placeholder)
                }
            }
        }
    }
}

@Immutable
private class Suite(
    val items: List<NavigationSuiteItem>,
    val search: NavigationSuiteSearch?,
    val barTabs: Set<KClass<*>>,
    val suiteTabs: Set<KClass<*>>,
)

@Composable
private fun rememberSuite(
    type: NavigationSuiteType,
    state: NavigationState,
    destinations: List<NavigationSuiteDestination>,
): Suite {
    val items = destinations.filterNot { it.isSearch }.map { key(it.key) { it.item() } }
    val searchItem = destinations.firstOrNull { it.isSearch }?.let { key(it.key) { it.item() } }
    val query = rememberTextFieldState()
    val search = remember(searchItem?.key, searchItem?.label, query) {
        searchItem?.let { NavigationSuiteSearch(it.key, query, it.label) }
    }
    val searching = search != null && state.currentTopLevel == search.key
    LaunchedEffect(searching) {
        if (!searching) query.clearText()
    }
    return remember(type, items, search) {
        val itemTabs = items.map { it.key::class }.toSet()
        val searchInSuite = type == NavigationSuiteType.Sidebar || type == NavigationSuiteType.TabBar
        Suite(
            items = items,
            search = search,
            barTabs = if (type == NavigationSuiteType.Bar) itemTabs else emptySet(),
            suiteTabs = if (searchInSuite && search != null) itemTabs + search.key::class else itemTabs,
        )
    }
}

@Composable
private fun SharedTransitionScope.Scenes(
    entries: List<NavEntry<NavKey>>,
    navigator: DefaultNavigator,
    suite: Suite?,
    placeholder: @Composable () -> Unit,
) {
    val sharedTransitionScope = this
    val atRoot = navigator.currentDestination is TopLevelNavKey
    val barTabs = suite?.barTabs.orEmpty()
    val suiteTabs = suite?.suiteTabs.orEmpty()
    val tabSwitch = { from: Scene<NavKey>, to: Scene<NavKey> ->
        val fromTab = from.tab()
        val toTab = to.tab()
        fromTab != toTab && fromTab in suiteTabs && toTab in suiteTabs
    }
    BoxWithConstraints {
        val listDetail = rememberListDetailSceneStrategy<NavKey>(ListPaneWidth, placeholder)
        val bar = rememberNavigationBarSceneDecoratorStrategy<NavKey>(
            sharedTransitionScope = sharedTransitionScope,
            hasBar = { scene ->
                scene.entries.any { entry -> entry.topLevelKey?.let { it::class in barTabs } == true }
            },
            targetHasBar = { atRoot && navigator.currentTopLevel?.let { it::class in barTabs } == true },
            layout = { barSlot, content -> NavigationSuiteBarLayout(bar = barSlot, content = content) },
        ) {
            if (suite != null) {
                NavigationSuiteBar(
                    items = suite.items,
                    selected = navigator.currentTopLevel,
                    onSelect = { key -> navigator.selectTab(key as TopLevelNavKey) },
                )
            }
        }
        val sceneState = rememberSceneState(
            entries = entries,
            sceneStrategies = if (maxWidth >= TwoPaneWidth) [listDetail] else [],
            sceneDecoratorStrategies = [bar],
            sharedTransitionScope = sharedTransitionScope,
            onBack = navigator::navigateBack,
        )
        val navigationEventState = rememberNavigationEventState(sceneState)
        NavigationBackHandler(sceneState, navigationEventState, onBackCompleted = navigator::navigateBack)
        val transitions = rememberNavTransitions<Scene<NavKey>>()
        NavDisplay(
            sceneState = sceneState,
            navigationEventState = navigationEventState,
            // Hack: Surface makes its content fill it, and a transition clips a screen by making it smaller.
            modifier = Modifier.wrapContentSize(Alignment.TopStart),
            transitionSpec = {
                if (tabSwitch(initialState, targetState)) TabTransition else transitions.push(this)
            },
            popTransitionSpec = {
                if (tabSwitch(initialState, targetState)) TabTransition else transitions.pop(this)
            },
            predictivePopTransitionSpec = { edge ->
                if (tabSwitch(initialState, targetState)) {
                    TabTransition
                } else {
                    transitions.predictivePop(this, edge)
                }
            },
        )
    }
}

private fun Scene<*>.tab(): KClass<*>? =
    (previousEntries + entries).lastOrNull { it.topLevelKey != null }?.topLevelKey?.let { it::class }

private val TabTransition: ContentTransform =
    fadeIn(tween(TAB_MILLIS)) togetherWith fadeOut(tween(TAB_MILLIS))

private val ListPaneWidth = 300.dp
private val TwoPaneWidth = 660.dp
private const val TAB_MILLIS = 150
