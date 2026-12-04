package com.xbot.kotogram.core.designsystem.component

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.icon.KotogramIcons
import com.xbot.kotogram.core.designsystem.style.ProvideFormFactor
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class NavigationSuiteScaffoldTest {
    @Test
    fun railReportsAChildWhoseKeyIsItsTabsAsAChild() = assertSelections(NavigationSuiteType.Rail, laptop = false)

    @Test
    fun sidebarReportsAChildWhoseKeyIsItsTabsAsAChild() = assertSelections(NavigationSuiteType.Sidebar, laptop = true)

    private fun assertSelections(
        type: NavigationSuiteType,
        laptop: Boolean,
    ) = runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
        val selections = mutableListOf<String>()
        setContent {
            KotogramTheme(darkTheme = false, dynamicColor = false) {
                ProvideFormFactor(laptop = laptop) {
                    NavigationSuiteScaffold(
                        type = type,
                        items = Items,
                        selected = WORK,
                        onSelect = { selections += "tab $it" },
                        onSelectChild = { selections += "child $it" },
                    ) {}
                }
            }
        }
        onNodeWithText(ALL_CHATS).performClick()
        onNodeWithText(SETTINGS).performClick()
        assertEquals(listOf("child $CHATS", "tab $SETTINGS"), selections)
    }
}

private val Items: List<NavigationSuiteItem> = [
    NavigationSuiteItem(
        key = CHATS,
        label = "Chats",
        icon = KotogramIcons.TabChats,
        children = [
            NavigationSuiteItem(key = CHATS, label = ALL_CHATS, icon = KotogramIcons.Message),
            NavigationSuiteItem(key = WORK, label = "Work", icon = KotogramIcons.Folder),
        ],
    ),
    NavigationSuiteItem(key = SETTINGS, label = SETTINGS, icon = KotogramIcons.TabSettings),
]

private const val CHATS = "chats"
private const val WORK = "work"
private const val SETTINGS = "Settings"
private const val ALL_CHATS = "All chats"
private const val WIDTH = 900
private const val HEIGHT = 600
