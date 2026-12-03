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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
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
                val suite = rememberSuite(type, state, navigator, destinations)
                NavigationSuiteScaffold(
                    type = type,
                    items = suite.items,
                    selected = navigator.currentTopLevel,
                    onSelect = suite::select,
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

@Stable
private class Suite(
    val type: NavigationSuiteType,
    val items: List<NavigationSuiteItem>,
    val search: NavigationSuiteSearch?,
    private val tabs: List<Any>,
    private val navigator: DefaultNavigator,
) {
    fun select(key: Any) {
        if (key in tabs) navigator.selectTab(key as TopLevelNavKey) else navigator.navigate(key as NavKey)
    }

    fun hasBar(scene: Scene<*>): Boolean =
        type == NavigationSuiteType.Bar && scene.entries.any { entry -> isItem(entry.topLevelKey?.let { it::class }) }

    fun barShown(atRoot: Boolean): Boolean =
        type == NavigationSuiteType.Bar && atRoot && isItem(navigator.currentTopLevel?.let { it::class })

    fun isTabSwitch(
        from: Scene<*>,
        to: Scene<*>,
    ): Boolean {
        val fromTab = from.tab()
        val toTab = to.tab()
        return fromTab != toTab && inSuite(fromTab) && inSuite(toTab)
    }

    private fun isItem(tab: KClass<*>?): Boolean = tab != null && items.any { it.key::class == tab }

    private fun inSuite(tab: KClass<*>?): Boolean = isItem(tab) ||
        (
            type != NavigationSuiteType.Bar && type != NavigationSuiteType.Rail && tab != null &&
                search?.key?.let { it::class } == tab
            )
}

@Composable
private fun rememberSuite(
    type: NavigationSuiteType,
    state: NavigationState,
    navigator: DefaultNavigator,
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
    return remember(type, items, search, destinations, navigator) {
        Suite(type, items, search, destinations.map { it.key }, navigator)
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
    BoxWithConstraints {
        val listDetail = rememberListDetailSceneStrategy<NavKey>(ListPaneWidth, placeholder)
        val bar = rememberNavigationBarSceneDecoratorStrategy<NavKey>(
            sharedTransitionScope = sharedTransitionScope,
            hasBar = { scene -> suite?.hasBar(scene) == true },
            targetHasBar = { suite?.barShown(atRoot) == true },
            layout = { barSlot, content -> NavigationSuiteBarLayout(bar = barSlot, content = content) },
        ) {
            if (suite != null) NavigationSuiteBar(suite.items, navigator.currentTopLevel, suite::select)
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
                if (suite?.isTabSwitch(initialState, targetState) == true) TabTransition else transitions.push(this)
            },
            popTransitionSpec = {
                if (suite?.isTabSwitch(initialState, targetState) == true) TabTransition else transitions.pop(this)
            },
            predictivePopTransitionSpec = { edge ->
                if (suite?.isTabSwitch(initialState, targetState) == true) {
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
