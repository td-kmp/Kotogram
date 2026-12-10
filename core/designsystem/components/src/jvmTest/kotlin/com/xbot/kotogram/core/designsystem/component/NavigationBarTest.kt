package com.xbot.kotogram.core.designsystem.component

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.icon.KotogramIcons
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class NavigationBarTest {
    @Test
    fun aTabsRootReportsTheTabTapped() = runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
        val selections = mutableListOf<Any>()
        setContent {
            KotogramTheme(darkTheme = false, dynamicColor = false) {
                NavigationBarHost(items = Items, selected = CHATS, onSelect = { selections += it }) {
                    NavigationBarLayout {}
                }
            }
        }
        onNodeWithText(SETTINGS).performClick()
        onNodeWithText(CHATS).performClick()
        assertEquals(listOf<Any>(SETTINGS, CHATS), selections)
    }
}

private val Items: List<NavigationBarItem> = [
    NavigationBarItem(key = CHATS, label = CHATS, icon = KotogramIcons.TabChats, badge = "3"),
    NavigationBarItem(key = SETTINGS, label = SETTINGS, icon = KotogramIcons.TabSettings),
]

private const val CHATS = "Chats"
private const val SETTINGS = "Settings"
private const val WIDTH = 400
private const val HEIGHT = 600
