package com.xbot.kotogram.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.icon.KotogramIcons
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ScrollEdgeEffectTest {
    @Test
    fun theTopEdgeShowsOnceTheListLeavesItsStart() = runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
        lateinit var list: LazyListState
        lateinit var behavior: TopAppBarScrollBehavior
        setContent {
            KotogramTheme(darkTheme = true, dynamicColor = false) {
                list = rememberLazyListState()
                behavior = rememberTopAppBarScrollBehavior()
                Box(Modifier.fillMaxSize()) {
                    Rows(list, Modifier.topAppBarScrollSource(behavior, list))
                    TopAppBar(title = { Text(TITLE) }, scrollBehavior = behavior)
                }
            }
        }
        waitForIdle()
        assertFalse(behavior.edge.isContentUnderEdge)
        assertEquals(0f, behavior.edge.visibility.value)

        runOnIdle { list.requestScrollToItem(ROWS / 2) }
        mainClock.advanceTimeBy(FADE_MILLIS)
        waitForIdle()
        assertTrue(behavior.edge.isContentUnderEdge)
        assertEquals(1f, behavior.edge.visibility.value)
    }

    @Test
    fun theBottomEdgeFollowsTheListsEndUnderADockedBar() = runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
        lateinit var list: LazyListState
        var edge: ScrollEdgeState? = null
        var taken = -1
        setContent {
            KotogramTheme(darkTheme = true, dynamicColor = false) {
                list = rememberLazyListState()
                NavigationBarHost(
                    bar = {
                        NavigationBar(
                            items = Items,
                            selected = CHATS,
                            onSelect = {},
                            modifier = Modifier.testTag(BAR),
                        )
                    },
                ) {
                    NavigationBarLayout {
                        val info = LocalNavigationBar.current
                        edge = info.slot?.edge
                        Rows(list, Modifier.navigationBarScrollSource(list))
                        taken = info.insets.getBottom(LocalDensity.current)
                    }
                }
            }
        }
        mainClock.advanceTimeBy(FADE_MILLIS)
        waitForIdle()
        val bar = onNodeWithTag(BAR).getBoundsInRoot()
        assertEquals(with(density) { (bar.bottom - bar.top).roundToPx() }, taken)
        assertEquals(HEIGHT / density.density, bar.bottom.value, 1f)
        assertTrue(checkNotNull(edge).isContentUnderEdge)
        assertEquals(1f, checkNotNull(edge).visibility.value)

        runOnIdle { list.requestScrollToItem(ROWS - 1) }
        mainClock.advanceTimeBy(FADE_MILLIS)
        waitForIdle()
        assertFalse(checkNotNull(edge).isContentUnderEdge)
        assertEquals(0f, checkNotNull(edge).visibility.value)
    }
}

@Composable
private fun Rows(
    state: LazyListState,
    modifier: Modifier = Modifier,
) {
    LazyColumn(state = state, modifier = modifier.fillMaxSize()) {
        items(ROWS) { index -> Text("Row $index", Modifier.height(ROW_HEIGHT.dp)) }
    }
}

private val Items: List<NavigationBarItem> = [
    NavigationBarItem(key = CHATS, label = CHATS, icon = KotogramIcons.TabChats),
    NavigationBarItem(key = SETTINGS, label = SETTINGS, icon = KotogramIcons.TabSettings),
]

private const val TITLE = "Chats"
private const val CHATS = "Chats tab"
private const val SETTINGS = "Settings"
private const val BAR = "bar"
private const val ROWS = 60
private const val ROW_HEIGHT = 48
private const val FADE_MILLIS = 1000L
private const val WIDTH = 400
private const val HEIGHT = 600
