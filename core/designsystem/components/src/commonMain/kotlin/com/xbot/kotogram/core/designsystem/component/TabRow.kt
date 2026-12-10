@file:OptIn(androidx.compose.foundation.style.ExperimentalFoundationStyleApi::class)

package com.xbot.kotogram.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.TabIndicatorScope
import androidx.compose.material3.TabPosition
import androidx.compose.material3.TabRowDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.style.AdaptiveStyleScope
import com.xbot.kotogram.core.designsystem.style.ComponentStyle
import com.xbot.kotogram.core.designsystem.style.DefaultStyleResolver
import com.xbot.kotogram.core.designsystem.style.MediaQueryInfo
import com.xbot.kotogram.core.designsystem.style.StyleResolver
import com.xbot.kotogram.core.designsystem.style.rememberStyle
import kotlin.math.abs
import androidx.compose.material3.Tab as MaterialTab

@Composable
fun TabRow(
    pagerState: PagerState,
    modifier: Modifier = Modifier,
    style: TabRowStyle = TabRowStyle,
    tabs: @Composable () -> Unit,
) {
    val rowStyle = rememberStyle(::TabRowStyleScope, TabRowStyle.Adaptive then style)
    PrimaryScrollableTabRow(
        selectedTabIndex = pagerState.currentPage,
        modifier = modifier,
        containerColor = rowStyle.containerColor,
        contentColor = rowStyle.selectedContentColor,
        edgePadding = EdgePadding,
        indicator = {
            TabRowDefaults.PrimaryIndicator(
                modifier = Modifier.pagerIndicatorOffset(pagerState),
                width = Dp.Unspecified,
                color = rowStyle.indicatorColor,
            )
        },
        divider = {},
        tabs = tabs,
    )
}

@Composable
fun Tab(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    MaterialTab(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        unselectedContentColor = KotogramTheme.colors.onSurfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = TabPadding).height(TabHeight),
            horizontalArrangement = Arrangement.spacedBy(TabGap),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

// Adapted from InfinNews' pagerTabIndicatorOffset on Material 3's tabIndicatorLayout: the indicator spans the tab's content.
context(scope: TabIndicatorScope)
private fun Modifier.pagerIndicatorOffset(pagerState: PagerState): Modifier = with(scope) {
    tabIndicatorLayout { measurable, constraints, tabPositions ->
        if (tabPositions.isEmpty()) return@tabIndicatorLayout layout(constraints.maxWidth, 0) {}
        val current = tabPositions[pagerState.currentPage.coerceAtMost(tabPositions.lastIndex)]
        val fraction = pagerState.currentPageOffsetFraction
        val next = tabPositions.getOrNull(pagerState.currentPage + if (fraction > 0) 1 else -1)
        val width = if (next ==
            null
        ) current.contentWidth else lerp(current.contentWidth, next.contentWidth, abs(fraction))
        val left = if (next == null) current.contentLeft else lerp(current.contentLeft, next.contentLeft, abs(fraction))
        val placeable = measurable.measure(
            Constraints(
                minWidth = width.roundToPx(),
                maxWidth = width.roundToPx(),
                minHeight = 0,
                maxHeight = constraints.maxHeight,
            ),
        )
        // Workaround: the row centres the indicator in the selected tab, so the offset takes that back.
        val centering = maxOf(0, (current.width.roundToPx() - constraints.maxWidth) / 2)
        layout(constraints.maxWidth, placeable.height) {
            placeable.placeRelative(left.roundToPx() - centering, 0)
        }
    }
}

private val TabPosition.contentLeft: Dp
    get() = left + (width - contentWidth) / 2

fun interface TabRowStyle : ComponentStyle<TabRowStyleScope> {
    companion object : TabRowStyle {
        override fun TabRowStyleScope.applyStyle() {}

        val Default = TabRowStyle {
            containerColor(Color.Transparent)
            selectedContentColor(theme.colors.primary)
            indicatorColor(theme.colors.primary)
        }

        val Adaptive = Default
    }
}

infix fun TabRowStyle.then(other: TabRowStyle): TabRowStyle = when {
    other === TabRowStyle -> this

    this === TabRowStyle -> other

    else -> TabRowStyle {
        with(this@then) { applyStyle() }
        with(other) { applyStyle() }
    }
}

class TabRowStyleScope(
    val theme: KotogramTheme.Values,
    override val mediaQueryInfo: MediaQueryInfo,
) : AdaptiveStyleScope<TabRowStyleScope>,
    StyleResolver by DefaultStyleResolver() {

    var containerColor: Color = Color.Unspecified
        private set

    var selectedContentColor: Color = Color.Unspecified
        private set

    var indicatorColor: Color = Color.Unspecified
        private set

    fun containerColor(color: Color) {
        containerColor = color
    }

    fun selectedContentColor(color: Color) {
        selectedContentColor = color
    }

    fun indicatorColor(color: Color) {
        indicatorColor = color
    }
}

private val EdgePadding = 8.dp
private val TabPadding = 16.dp
private val TabHeight = 48.dp
private val TabGap = 6.dp
