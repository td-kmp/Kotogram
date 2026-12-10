package com.xbot.kotogram.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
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
fun NavigationBarHost(
    items: List<NavigationBarItem>,
    selected: Any?,
    onSelect: (Any) -> Unit,
    search: NavigationBarSearch? = null,
    style: NavigationBarStyle = NavigationBarStyle,
    content: @Composable () -> Unit,
) {
    val barStyle = rememberStyle(::NavigationBarStyleScope, NavigationBarStyle.Adaptive then style)
    val bar = NavigationBarModel(items, selected, onSelect, search, barStyle)
    CompositionLocalProvider(LocalNavigationBar provides NavigationBarInfo(bar = bar)) {
        with(LocalNavigationBarOverride.current) { bar.Host(content) }
    }
}

@Composable
fun NavigationBarLayout(
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    content: @Composable () -> Unit,
) {
    val bar = LocalNavigationBar.current.bar
    if (bar == null) {
        Box(modifier) { content() }
        return
    }
    with(LocalNavigationBarOverride.current) { bar.Layout(visible, modifier, content) }
}

internal class NavigationBarModel(
    val items: List<NavigationBarItem>,
    val selected: Any?,
    val onSelect: (Any) -> Unit,
    val search: NavigationBarSearch?,
    val style: NavigationBarStyleScope,
)

internal interface NavigationBarOverride {
    @Composable
    fun NavigationBarModel.Host(content: @Composable () -> Unit)

    @Composable
    fun NavigationBarModel.Layout(
        visible: Boolean,
        modifier: Modifier,
        content: @Composable () -> Unit,
    )
}

internal object DefaultNavigationBarOverride : NavigationBarOverride {
    @Composable
    override fun NavigationBarModel.Host(content: @Composable () -> Unit) = content()

    @Composable
    override fun NavigationBarModel.Layout(
        visible: Boolean,
        modifier: Modifier,
        content: @Composable () -> Unit,
    ) {
        val shown = items.any { it.key == selected }
        Column(modifier) {
            Box(
                Modifier
                    .weight(1f)
                    .then(
                        if (shown) {
                            Modifier.consumeWindowInsets(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                        } else {
                            Modifier
                        },
                    ),
            ) { content() }
            if (shown) {
                ShortNavigationBar(containerColor = style.containerColor) {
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
            containerColor(theme.colors.surfaceContainer)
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

@Immutable
class NavigationBarInfo internal constructor(
    val insets: WindowInsets = WindowInsets(0),
    val search: NavigationBarSearch? = null,
    internal val bar: NavigationBarModel? = null,
)

val LocalNavigationBar: ProvidableCompositionLocal<NavigationBarInfo> = compositionLocalOf { NavigationBarInfo() }
