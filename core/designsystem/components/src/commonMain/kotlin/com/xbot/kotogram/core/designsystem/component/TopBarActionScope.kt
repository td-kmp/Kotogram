package com.xbot.kotogram.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.vector.ImageVector

// Adapted from Material 3's AppBarScope: items, not composables, so a look can group them; the prominent item is ours.
sealed interface TopBarActionScope {
    fun clickableItem(
        onClick: () -> Unit,
        icon: ImageVector,
        label: String,
        enabled: Boolean = true,
    )

    fun prominentItem(
        onClick: () -> Unit,
        icon: ImageVector,
        label: String,
        enabled: Boolean = true,
    )

    fun customItem(content: @Composable () -> Unit)
}

internal sealed interface TopBarAction {
    @Immutable
    class Icon(
        val onClick: () -> Unit,
        val icon: ImageVector,
        val label: String,
        val enabled: Boolean,
        val prominent: Boolean,
    ) : TopBarAction

    @Immutable
    class Custom(
        val content: @Composable () -> Unit,
    ) : TopBarAction
}

private class DefaultTopBarActionScope : TopBarActionScope {
    val items: MutableList<TopBarAction> = []

    override fun clickableItem(
        onClick: () -> Unit,
        icon: ImageVector,
        label: String,
        enabled: Boolean,
    ) {
        items += TopBarAction.Icon(onClick, icon, label, enabled, prominent = false)
    }

    override fun prominentItem(
        onClick: () -> Unit,
        icon: ImageVector,
        label: String,
        enabled: Boolean,
    ) {
        items += TopBarAction.Icon(onClick, icon, label, enabled, prominent = true)
    }

    override fun customItem(content: @Composable () -> Unit) {
        items += TopBarAction.Custom(content)
    }
}

@Composable
internal fun rememberTopBarActions(content: TopBarActionScope.() -> Unit): State<List<TopBarAction>> {
    val latest = rememberUpdatedState(content)
    return remember { derivedStateOf { DefaultTopBarActionScope().apply(latest.value).items.toList() } }
}
