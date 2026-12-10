package com.xbot.kotogram.core.designsystem.component

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.icon.KotogramIcons
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

@OptIn(ExperimentalTestApi::class)
class NavigationBarTest {
    @Test
    fun aTabsRootReportsTheTabTapped() = runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
        val selections = mutableListOf<Any>()
        setContent {
            KotogramTheme(darkTheme = false, dynamicColor = false) {
                NavigationBarHost(
                    bar = { NavigationBar(items = Items, selected = CHATS, onSelect = { selections += it }) },
                ) {
                    NavigationBarLayout {}
                }
            }
        }
        onNodeWithText(SETTINGS).performClick()
        onNodeWithText(CHATS).performClick()
        assertEquals(listOf<Any>(SETTINGS, CHATS), selections)
    }

    @Test
    fun aFloatingBarGivesTheRootWhatItTakesAndHidesWithIt() = runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
        var visible by mutableStateOf(true)
        var info = NavigationBarInfo()
        var shown: Boolean? = null
        setContent {
            CompositionLocalProvider(LocalNavigationBarHostOverride provides FloatingNavigationBarHostOverride) {
                NavigationBarHost(
                    bar = {
                        val slot = checkNotNull(LocalNavigationBarSlot.current)
                        slot.takenInsets = WindowInsets(bottom = TAKEN.dp)
                        slot.search = Search
                        shown = slot.isShown
                    },
                ) {
                    NavigationBarLayout(visible = visible) { info = LocalNavigationBar.current }
                }
            }
        }
        waitForIdle()
        assertSame(Search, info.search)
        assertEquals(with(density) { TAKEN.dp.roundToPx() }, info.insets.getBottom(density))
        assertEquals(true, shown)

        visible = false
        waitForIdle()
        assertEquals(false, shown)
    }
}

private val Items: List<NavigationBarItem> = [
    NavigationBarItem(key = CHATS, label = CHATS, icon = KotogramIcons.TabChats, badge = "3"),
    NavigationBarItem(key = SETTINGS, label = SETTINGS, icon = KotogramIcons.TabSettings),
]

private val Search = NavigationBarSearch(key = SEARCH, query = TextFieldState(), placeholder = SEARCH)

private const val CHATS = "Chats"
private const val SETTINGS = "Settings"
private const val SEARCH = "Search"
private const val TAKEN = 64
private const val WIDTH = 400
private const val HEIGHT = 600
