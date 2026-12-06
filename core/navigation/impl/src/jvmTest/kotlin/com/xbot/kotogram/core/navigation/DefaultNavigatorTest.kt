package com.xbot.kotogram.core.navigation

import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultNavigatorTest {
    private val state = NavigationState(stacks = [[Chats()]], current = 0)
    private val navigator = DefaultNavigator(state)

    @Test
    fun aScreenGoesOnTheCurrentTab() {
        navigator.navigate(Chat(1))

        assertEquals([Chats(), Chat(1)], navigator.backStack)
    }

    @Test
    fun aTabOpensOnItsFirstVisitAndKeepsItsStack() {
        navigator.navigate(Chat(1))
        navigator.navigate(Settings)
        navigator.navigate(Language)
        navigator.navigate(Chats())

        assertEquals([Chats(), Chat(1)], navigator.backStack)
        navigator.navigate(Settings)
        assertEquals([Settings, Language], navigator.backStack)
    }

    @Test
    fun aKeyOfTheTabsClassReplacesItsRootAndKeepsTheRest() {
        navigator.navigate(Chat(1))
        navigator.navigate(Chats(folder = 3))

        assertEquals([Chats(folder = 3), Chat(1)], navigator.backStack)
        assertEquals(Chats(folder = 3), navigator.currentTopLevel)
    }

    @Test
    fun backFromAnotherTabsRootReturnsToTheStartWhereTheSuiteSaysSo() {
        state.returnsToStartTab = true
        navigator.navigate(Settings)

        assertEquals([Chats(), Settings], navigator.backStack)
        navigator.navigateBack()
        assertEquals([Chats()], navigator.backStack)
    }

    @Test
    fun backFromAnotherTabsRootDoesNothingWhereTabsAreIndependent() {
        navigator.navigate(Settings)
        navigator.navigateBack()

        assertEquals([Settings], navigator.backStack)
    }

    @Test
    fun aRootOfTheSameClassKeepsTheTabs() {
        navigator.navigate(Chats(folder = 3))
        navigator.navigate(Settings)
        navigator.setRoot(Chats())

        navigator.navigate(Chats(folder = 3))
        assertEquals([Chats(folder = 3)], navigator.backStack)
        navigator.navigate(Settings)
        assertEquals([Settings], navigator.backStack)
    }

    @Test
    fun anotherRootStartsOver() {
        navigator.navigate(Settings)
        navigator.setRoot(Login)

        assertEquals([Login], navigator.backStack)
        assertEquals(null, navigator.currentTopLevel)
    }

    private data class Chats(
        val folder: Int = 0,
    ) : TopLevelNavKey

    private data object Settings : TopLevelNavKey

    private data object Language : NavKey

    private data object Login : NavKey

    private data class Chat(
        val id: Long,
    ) : NavKey
}
