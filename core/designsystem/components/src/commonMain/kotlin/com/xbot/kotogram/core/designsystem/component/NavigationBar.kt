package com.xbot.kotogram.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.style.AdaptiveStyleScope
import com.xbot.kotogram.core.designsystem.style.ComponentStyle
import com.xbot.kotogram.core.designsystem.style.DefaultStyleResolver
import com.xbot.kotogram.core.designsystem.style.MediaQueryInfo
import com.xbot.kotogram.core.designsystem.style.StyleResolver
import com.xbot.kotogram.core.designsystem.style.rememberStyle

@Composable
fun NavigationBar(
    items: List<NavigationBarItem>,
    selected: Any?,
    onSelect: (Any) -> Unit,
    modifier: Modifier = Modifier,
    search: NavigationBarSearch? = null,
    style: NavigationBarStyle = NavigationBarStyle,
) {
    val barStyle = rememberStyle(::NavigationBarStyleScope, NavigationBarStyle.Adaptive then style)
    with(LocalNavigationBarOverride.current) {
        NavigationBarOverrideScope(items, selected, onSelect, modifier, search, barStyle).NavigationBar()
    }
}

internal interface NavigationBarOverride {
    @Composable
    fun NavigationBarOverrideScope.NavigationBar()
}

internal class NavigationBarOverrideScope(
    val items: List<NavigationBarItem>,
    val selected: Any?,
    val onSelect: (Any) -> Unit,
    val modifier: Modifier,
    val search: NavigationBarSearch?,
    val style: NavigationBarStyleScope,
) {
    val selectsItem: Boolean
        get() = items.any { it.key == selected }
}

internal object DefaultNavigationBarOverride : NavigationBarOverride {
    @Composable
    override fun NavigationBarOverrideScope.NavigationBar() {
        if (!selectsItem) return
        val edge = LocalNavigationBarSlot.current?.edge
        ShortNavigationBar(
            modifier = modifier
                .background(style.containerColor)
                .then(if (edge != null) Modifier.scrollEdgeEffect(edge) else Modifier),
            containerColor = Color.Transparent,
        ) {
            items.forEach { item ->
                ShortNavigationBarItem(
                    selected = item.key == selected,
                    onClick = { onSelect(item.key) },
                    icon = { BadgedIcon(item) },
                    label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }
    }
}

internal val LocalNavigationBarOverride: ProvidableCompositionLocal<NavigationBarOverride> =
    staticCompositionLocalOf { DefaultNavigationBarOverride }

@Composable
private fun BadgedIcon(item: NavigationBarItem) {
    val badge = item.badge
    if (badge == null) {
        Icon(item.icon, contentDescription = null)
        return
    }
    BadgedBox(
        badge = {
            Badge(
                containerColor = if (item.mutedBadge) KotogramTheme.colors.outline else KotogramTheme.colors.primary,
                contentColor = if (item.mutedBadge) KotogramTheme.colors.surface else KotogramTheme.colors.onPrimary,
            ) { Text(badge) }
        },
    ) {
        Icon(item.icon, contentDescription = null)
    }
}

fun interface NavigationBarStyle : ComponentStyle<NavigationBarStyleScope> {
    companion object : NavigationBarStyle {
        override fun NavigationBarStyleScope.applyStyle() {}

        val Default = NavigationBarStyle {
            containerColor(theme.colors.surface)
        }

        val Adaptive = Default
    }
}

infix fun NavigationBarStyle.then(other: NavigationBarStyle): NavigationBarStyle = when {
    other === NavigationBarStyle -> this

    this === NavigationBarStyle -> other

    else -> NavigationBarStyle {
        with(this@then) { applyStyle() }
        with(other) { applyStyle() }
    }
}

class NavigationBarStyleScope(
    val theme: KotogramTheme.Values,
    override val mediaQueryInfo: MediaQueryInfo,
) : AdaptiveStyleScope<NavigationBarStyleScope>,
    StyleResolver by DefaultStyleResolver() {

    var containerColor: Color = Color.Unspecified
        private set

    fun containerColor(color: Color) {
        containerColor = color
    }
}

@Immutable
data class NavigationBarItem(
    val key: Any,
    val label: String,
    val icon: ImageVector,
    val badge: String? = null,
    val mutedBadge: Boolean = false,
)

@Stable
class NavigationBarSearch(
    val key: Any,
    val query: TextFieldState,
    val placeholder: String,
)
