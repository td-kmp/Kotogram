@file:OptIn(androidx.compose.foundation.style.ExperimentalFoundationStyleApi::class)

package com.xbot.kotogram.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.MutableWindowInsets
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.component.platform.windowChrome
import com.xbot.kotogram.core.designsystem.component.platform.windowDragArea
import com.xbot.kotogram.core.designsystem.style.AdaptiveStyleScope
import com.xbot.kotogram.core.designsystem.style.ComponentStyle
import com.xbot.kotogram.core.designsystem.style.DefaultStyleResolver
import com.xbot.kotogram.core.designsystem.style.MediaQueryInfo
import com.xbot.kotogram.core.designsystem.style.StyleResolver
import com.xbot.kotogram.core.designsystem.style.laptop
import com.xbot.kotogram.core.designsystem.style.mediaQueryInfo
import com.xbot.kotogram.core.designsystem.style.rememberStyle
import com.xbot.kotogram.core.designsystem.theme.currentPlatform
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

enum class NavigationSuiteType { Bar, Rail, Sidebar, TabBar }

val NavigationSuiteType.returnsToStartTab: Boolean
    get() = this == NavigationSuiteType.Bar || this == NavigationSuiteType.Rail

// Adapted from Material 3's NavigationSuiteScaffoldDefaults.navigationSuiteType, without the posture: a bar where the window is narrow or low, a rail otherwise.
@Composable
fun currentNavigationSuiteType(): NavigationSuiteType {
    val size = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.toSize().toDpSize() }
    return when {
        mediaQueryInfo().isLaptop -> NavigationSuiteType.Sidebar
        currentPlatform.isApple -> NavigationSuiteType.TabBar
        size.width < CompactWidth || size.height < CompactHeight -> NavigationSuiteType.Bar
        else -> NavigationSuiteType.Rail
    }
}

@Immutable
data class NavigationSuiteItem(
    val key: Any,
    val label: String,
    val icon: ImageVector,
    val badge: NavigationSuiteBadge? = null,
    val children: List<NavigationSuiteItem> = emptyList(),
)

@Immutable
data class NavigationSuiteBadge(
    val text: String,
    val muted: Boolean,
)

interface NavigationSuiteDestination {
    val key: Any
    val isSearch: Boolean get() = false

    @Composable
    fun item(): NavigationSuiteItem
}

@Stable
class NavigationSuiteSearch(
    val key: Any,
    val query: TextFieldState,
    val placeholder: String,
)

@Immutable
class NavigationSuiteInfo(
    val insets: WindowInsets = WindowInsets(0),
    val showsChildren: Boolean = false,
    val search: NavigationSuiteSearch? = null,
    val coversWindowControls: Boolean = false,
)

val LocalNavigationSuite: ProvidableCompositionLocal<NavigationSuiteInfo> =
    compositionLocalOf { NavigationSuiteInfo() }

@Composable
fun NavigationSuiteScaffold(
    type: NavigationSuiteType,
    items: List<NavigationSuiteItem>,
    selected: Any?,
    onSelect: (Any) -> Unit,
    onSelectChild: (Any) -> Unit,
    modifier: Modifier = Modifier,
    search: NavigationSuiteSearch? = null,
    atRoot: Boolean = true,
    visible: Boolean = true,
    style: NavigationSuiteStyle = NavigationSuiteStyle,
    content: @Composable () -> Unit,
) {
    val suiteStyle = rememberStyle(::NavigationSuiteStyleScope, NavigationSuiteStyle.Adaptive then style)
    with(LocalNavigationSuiteOverride.current) {
        NavigationSuiteOverrideScope(
            type = type,
            items = items,
            selected = selected,
            onSelect = onSelect,
            onSelectChild = onSelectChild,
            search = search,
            atRoot = atRoot,
            visible = visible,
            modifier = modifier,
            style = suiteStyle,
            content = content,
        ).NavigationSuiteScaffold()
    }
}

@Composable
fun NavigationSuiteBar(
    items: List<NavigationSuiteItem>,
    selected: Any?,
    onSelect: (Any) -> Unit,
    modifier: Modifier = Modifier,
) {
    ShortNavigationBar(modifier, containerColor = Color.Transparent) {
        items.forEach { item ->
            ShortNavigationBarItem(
                selected = item.isSelected(selected),
                onClick = { onSelect(item.key) },
                icon = { BadgedIcon(item) },
                label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        }
    }
}

// Adapted from android/nav3-recipes' responsive navigation decorator: the scene runs under the bar, the bar's height reaches the scene as insets before the scene is measured.
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NavigationSuiteBarLayout(
    bar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val haze = rememberHazeState()
    val barInsets = remember { MutableWindowInsets() }
    val suite = LocalNavigationSuite.current
    val info = remember(suite, barInsets) {
        NavigationSuiteInfo(
            suite.insets.union(barInsets),
            suite.showsChildren,
            suite.search,
            suite.coversWindowControls,
        )
    }
    val edgeStyle = rememberStyle(::TopBarStyleScope, TopBarStyle.Adaptive).let {
        remember(it) { it.scrollEdgeEffectStyle() }
    }
    val navigationBarInset = WindowInsets.navigationBars.getBottom(LocalDensity.current)
    Layout(
        modifier = modifier,
        content = {
            Box(Modifier.layoutId(BarLayoutSlot.Content).hazeSource(haze)) {
                CompositionLocalProvider(LocalNavigationSuite provides info, content = content)
            }
            ScrollEdgeEffect(
                haze = haze,
                edge = ScrollEdge.Bottom,
                visible = true,
                inset = navigationBarInset,
                style = edgeStyle,
                modifier = Modifier.layoutId(BarLayoutSlot.Edge),
            )
            Box(Modifier.layoutId(BarLayoutSlot.Bar)) { bar() }
        },
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val barPlaceable = measurables.first { it.layoutId == BarLayoutSlot.Bar }.measure(loose)
        val barHeight = barPlaceable.height
        if (barInsets.insets.getBottom(this) != barHeight) barInsets.insets = WindowInsets(bottom = barHeight)
        val content = measurables.first { it.layoutId == BarLayoutSlot.Content }.measure(constraints)
        val edge = measurables.first { it.layoutId == BarLayoutSlot.Edge }
            .measure(Constraints.fixed(constraints.maxWidth, barHeight))
        layout(constraints.maxWidth, constraints.maxHeight) {
            content.placeRelative(0, 0)
            edge.placeRelative(0, constraints.maxHeight - barHeight)
            barPlaceable.placeRelative(0, constraints.maxHeight - barHeight)
        }
    }
}

private enum class BarLayoutSlot { Content, Edge, Bar }

internal interface NavigationSuiteOverride {
    @Composable
    fun NavigationSuiteOverrideScope.NavigationSuiteScaffold()
}

internal class NavigationSuiteOverrideScope(
    val type: NavigationSuiteType,
    val items: List<NavigationSuiteItem>,
    val selected: Any?,
    val onSelect: (Any) -> Unit,
    val onSelectChild: (Any) -> Unit,
    val search: NavigationSuiteSearch?,
    val atRoot: Boolean,
    val visible: Boolean,
    val modifier: Modifier,
    val style: NavigationSuiteStyleScope,
    val content: @Composable () -> Unit,
)

internal object DefaultNavigationSuiteOverride : NavigationSuiteOverride {
    @Composable
    override fun NavigationSuiteOverrideScope.NavigationSuiteScaffold() {
        val info = remember(type, search) {
            NavigationSuiteInfo(
                showsChildren = type == NavigationSuiteType.Rail || type == NavigationSuiteType.Sidebar,
                search = search.takeIf { type == NavigationSuiteType.Sidebar },
                coversWindowControls = type == NavigationSuiteType.Sidebar,
            )
        }
        Row(modifier.fillMaxSize()) {
            when (type) {
                NavigationSuiteType.Rail -> NavigationSuiteRail(items, selected, onSelect, onSelectChild)

                NavigationSuiteType.Sidebar -> NavigationSuiteSidebar(
                    items,
                    selected,
                    onSelect,
                    onSelectChild,
                    search,
                    style,
                )

                NavigationSuiteType.Bar, NavigationSuiteType.TabBar -> Unit
            }
            Box(Modifier.weight(1f).fillMaxHeight()) {
                CompositionLocalProvider(LocalNavigationSuite provides info, content = content)
            }
        }
    }
}

internal val LocalNavigationSuiteOverride: ProvidableCompositionLocal<NavigationSuiteOverride> =
    staticCompositionLocalOf { DefaultNavigationSuiteOverride }

internal fun NavigationSuiteItem.isSelected(selected: Any?): Boolean =
    key == selected || children.any { it.key == selected }

@Composable
private fun NavigationSuiteRail(
    items: List<NavigationSuiteItem>,
    selected: Any?,
    onSelect: (Any) -> Unit,
    onSelectChild: (Any) -> Unit,
) {
    WideNavigationRail {
        items.forEach { item ->
            if (item.children.isEmpty()) {
                RailItem(item, item.isSelected(selected), onClick = { onSelect(item.key) })
            } else {
                item.children.forEach { child ->
                    RailItem(child, child.isSelected(selected), onClick = { onSelectChild(child.key) })
                }
            }
        }
    }
}

@Composable
private fun RailItem(
    item: NavigationSuiteItem,
    selected: Boolean,
    onClick: () -> Unit,
) {
    WideNavigationRailItem(
        selected = selected,
        onClick = onClick,
        icon = { BadgedIcon(item) },
        label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        railExpanded = false,
    )
}

@Composable
private fun BadgedIcon(item: NavigationSuiteItem) {
    val badge = item.badge
    if (badge == null) {
        Icon(item.icon, contentDescription = null)
        return
    }
    BadgedBox(
        badge = {
            Badge(
                containerColor = if (badge.muted) KotogramTheme.colors.outline else KotogramTheme.colors.primary,
                contentColor = if (badge.muted) KotogramTheme.colors.surface else KotogramTheme.colors.onPrimary,
            ) { Text(badge.text) }
        },
    ) {
        Icon(item.icon, contentDescription = null)
    }
}

@Composable
private fun NavigationSuiteSidebar(
    items: List<NavigationSuiteItem>,
    selected: Any?,
    onSelect: (Any) -> Unit,
    onSelectChild: (Any) -> Unit,
    search: NavigationSuiteSearch?,
    style: NavigationSuiteStyleScope,
) {
    val band = with(LocalDensity.current) { windowChrome()?.height?.toDp() ?: 0.dp }
    Row(Modifier.fillMaxHeight()) {
        Column(Modifier.width(SidebarWidth).fillMaxHeight().background(style.containerColor)) {
            Spacer(Modifier.fillMaxWidth().height(band).windowDragArea())
            if (search != null) {
                SearchField(
                    state = search.query,
                    textStyle = KotogramTheme.typography.bodyMedium.merge(color = KotogramTheme.colors.onSurface),
                    modifier = Modifier
                        .padding(horizontal = SidebarInset, vertical = SearchMargin)
                        .fillMaxWidth()
                        .onFocusChanged { if (it.isFocused) onSelect(search.key) },
                    placeholder = search.placeholder,
                    style = SidebarSearchFieldStyle,
                )
            }
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = SidebarInset),
                verticalArrangement = Arrangement.spacedBy(RowGap),
            ) {
                items.filter { it.children.isNotEmpty() }.forEach { section ->
                    Text(
                        text = section.label,
                        modifier = Modifier.padding(start = HeaderInset, top = HeaderTop, bottom = HeaderBottom),
                        style = style.headerTextStyle,
                    )
                    section.children.forEach { child ->
                        SidebarRow(child, child.isSelected(selected), style, onClick = { onSelectChild(child.key) })
                    }
                }
            }
            Column(
                Modifier.padding(start = SidebarInset, end = SidebarInset, bottom = SidebarInset),
                verticalArrangement = Arrangement.spacedBy(RowGap),
            ) {
                items.filter { it.children.isEmpty() }.forEach { item ->
                    SidebarRow(item, item.isSelected(selected), style, onClick = { onSelect(item.key) })
                }
            }
        }
        Box(Modifier.width(DividerWidth).fillMaxHeight().background(style.dividerColor))
    }
}

@Composable
private fun SidebarRow(
    item: NavigationSuiteItem,
    selected: Boolean,
    style: NavigationSuiteStyleScope,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(RowHeight)
            .clip(RowShape)
            .background(if (selected) style.selectedRowColor else Color.Transparent)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = RowPadding),
        horizontalArrangement = Arrangement.spacedBy(RowPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(item.icon, contentDescription = null, modifier = Modifier.size(RowIconSize), tint = style.iconColor)
        Text(
            text = item.label,
            modifier = Modifier.weight(1f),
            style = style.rowTextStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        item.badge?.let { Text(it.text, style = style.badgeTextStyle, maxLines = 1) }
    }
}

private val SidebarSearchFieldStyle = SearchFieldStyle {
    laptop { containerMinHeight(SearchHeight) }
}

fun interface NavigationSuiteStyle : ComponentStyle<NavigationSuiteStyleScope> {
    companion object : NavigationSuiteStyle {
        override fun NavigationSuiteStyleScope.applyStyle() {}

        val Default = NavigationSuiteStyle {
            containerColor(theme.colors.surfaceContainer)
            dividerColor(theme.colors.outlineVariant)
            selectedRowColor(theme.colors.onSurface.copy(alpha = SELECTED_ROW_ALPHA))
            iconColor(theme.colors.primary)
            headerTextStyle(theme.typography.labelSmallEmphasized.merge(color = theme.colors.onSurfaceVariant))
            rowTextStyle(theme.typography.bodyMedium.merge(color = theme.colors.onSurface))
            badgeTextStyle(theme.typography.bodySmall.merge(color = theme.colors.onSurfaceVariant))
        }

        val Adaptive = Default
    }
}

infix fun NavigationSuiteStyle.then(other: NavigationSuiteStyle): NavigationSuiteStyle = when {
    other === NavigationSuiteStyle -> this

    this === NavigationSuiteStyle -> other

    else -> NavigationSuiteStyle {
        with(this@then) { applyStyle() }
        with(other) { applyStyle() }
    }
}

class NavigationSuiteStyleScope(
    val theme: KotogramTheme.Values,
    override val mediaQueryInfo: MediaQueryInfo,
) : AdaptiveStyleScope<NavigationSuiteStyleScope>,
    StyleResolver by DefaultStyleResolver() {

    var containerColor: Color = Color.Unspecified
        private set

    var dividerColor: Color = Color.Unspecified
        private set

    var selectedRowColor: Color = Color.Unspecified
        private set

    var iconColor: Color = Color.Unspecified
        private set

    var headerTextStyle: TextStyle = TextStyle.Default
        private set

    var rowTextStyle: TextStyle = TextStyle.Default
        private set

    var badgeTextStyle: TextStyle = TextStyle.Default
        private set

    fun containerColor(color: Color) {
        containerColor = color
    }

    fun dividerColor(color: Color) {
        dividerColor = color
    }

    fun selectedRowColor(color: Color) {
        selectedRowColor = color
    }

    fun iconColor(color: Color) {
        iconColor = color
    }

    fun headerTextStyle(style: TextStyle) {
        headerTextStyle = style
    }

    fun rowTextStyle(style: TextStyle) {
        rowTextStyle = style
    }

    fun badgeTextStyle(style: TextStyle) {
        badgeTextStyle = style
    }
}

private val CompactWidth = 600.dp
private val CompactHeight = 480.dp
private val SidebarWidth = 216.dp
private val SidebarInset = 10.dp
private val SearchMargin = 9.dp
private val SearchHeight = 28.dp
private val HeaderInset = 8.dp
private val HeaderTop = 6.dp
private val HeaderBottom = 4.dp
private val RowHeight = 28.dp
private val RowGap = 2.dp
private val RowPadding = 8.dp
private val RowIconSize = 16.dp
private val RowShape = RoundedCornerShape(8.dp)
private val DividerWidth = 1.dp
private const val SELECTED_ROW_ALPHA = 0.12f
