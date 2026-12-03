package com.xbot.kotogram.core.navigation

import androidx.compose.runtime.mutableStateListOf

// Adapted from android/nav3-recipes, navscenedecorator/Navigator.kt: a key of a tab's class selects that tab and becomes its root.
class DefaultNavigator(
    private val state: NavigationState,
) : Navigator {
    override val backStack: List<NavKey>
        get() = state.stacksInUse.flatten()

    override val currentDestination: NavKey?
        get() = state.currentStack.lastOrNull()

    override val currentTopLevel: TopLevelNavKey?
        get() = state.currentTopLevel

    override fun navigate(key: NavKey) {
        if (key !is TopLevelNavKey) {
            state.stacks[state.current].add(key)
            return
        }
        val index = state.stacks.indexOfFirst { it.first()::class == key::class }
        if (index < 0) {
            state.stacks.add(mutableStateListOf(key))
            state.current = state.stacks.lastIndex
            return
        }
        val stack = state.stacks[index]
        if (stack.first() != key) stack[0] = key
        state.current = index
    }

    fun selectTab(key: TopLevelNavKey) {
        val index = state.stacks.indexOfFirst { it.first()::class == key::class }
        if (index < 0) navigate(key) else state.current = index
    }

    override fun navigateBack() {
        val stack = state.stacks[state.current]
        when {
            stack.size > 1 -> stack.removeAt(stack.lastIndex)
            state.current != 0 && state.returnsToStartTab -> state.current = 0
        }
    }

    override fun setRoot(key: NavKey) {
        if (state.stacks.first().first()::class == key::class) return
        state.stacks.clear()
        state.stacks.add(mutableStateListOf(key))
        state.current = 0
    }
}
