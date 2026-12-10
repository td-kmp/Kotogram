package com.xbot.kotogram.core.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultNavigatorTest {
    private val state = NavigationState(
        startRoute = Chats,
        topLevelRoute = mutableStateOf<TopLevelNavKey>(Chats),
        backStacks = mapOf(Chats to NavBackStack<NavKey>(Chats), Settings to NavBackStack<NavKey>(Settings)),
    )
    private val navigator = DefaultNavigator(state)

    @Test
    fun aScreenGoesOnTheCurrentStack() {
        navigator.navigate(Chat(1))

        assertEquals(listOf(Chats, Chat(1)), navigator.backStack)
    }

    @Test
    fun anotherTopLevelRouteGoesOverTheStartStackAndKeepsItsOwn() {
        navigator.navigate(Chat(1))
        navigator.navigate(Settings)
        navigator.navigate(Language)

        assertEquals(listOf(Chats, Chat(1), Settings, Language), navigator.backStack)
        navigator.navigate(Chats)
        assertEquals(listOf(Chats, Chat(1)), navigator.backStack)
        navigator.navigate(Settings)
        assertEquals(listOf(Chats, Chat(1), Settings, Language), navigator.backStack)
    }

    @Test
    fun backFromAnotherStacksRootReturnsToTheStart() {
        navigator.navigate(Settings)
        navigator.navigateBack()

        assertEquals(listOf<NavKey>(Chats), navigator.backStack)
        assertEquals(Chats, navigator.currentTopLevelDestination)
    }

    @Test
    fun backAtTheStartsRootDoesNothing() {
        navigator.navigateBack()

        assertEquals(listOf<NavKey>(Chats), navigator.backStack)
    }

    private data object Chats : TopLevelNavKey

    private data object Settings : TopLevelNavKey

    private data object Language : NavKey

    private data class Chat(
        val id: Long,
    ) : NavKey
}
