@file:OptIn(ExperimentalFoundationStyleApi::class)

package com.xbot.kotogram.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.style.ExperimentalFoundationStyleApi
import androidx.compose.foundation.style.size
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.TopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.PreviewKotogram
import com.xbot.kotogram.core.designsystem.PreviewKotogramLaptop
import com.xbot.kotogram.core.designsystem.component.platform.windowChrome
import com.xbot.kotogram.core.designsystem.component.platform.windowDragArea
import com.xbot.kotogram.core.designsystem.icon.KotogramIcons
import com.xbot.kotogram.core.designsystem.style.AdaptiveStyleScope
import com.xbot.kotogram.core.designsystem.style.ComponentStyle
import com.xbot.kotogram.core.designsystem.style.DefaultStyleResolver
import com.xbot.kotogram.core.designsystem.style.MediaQueryInfo
import com.xbot.kotogram.core.designsystem.style.StyleResolver
import com.xbot.kotogram.core.designsystem.style.mediaQueryInfo
import com.xbot.kotogram.core.designsystem.style.rememberStyle
import com.xbot.kotogram.core.designsystem.theme.currentPlatform
import kotlin.math.roundToInt
import androidx.compose.material3.TopAppBar as MaterialTopAppBar
import androidx.compose.material3.TopAppBarDefaults as MaterialTopAppBarDefaults
import androidx.compose.ui.unit.isSpecified as isDpSpecified

@Composable
fun TopAppBar(
    modifier: Modifier = Modifier,
    title: (@Composable () -> Unit)? = null,
    subtitle: (@Composable () -> Unit)? = null,
    navigationIcon: TopAppBarItem? = null,
    actions: List<TopAppBarItem> = [],
    windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    style: TopAppBarStyle = TopAppBarStyle,
    content: @Composable TopAppBarContentScope.() -> Unit = {},
) {
    TopAppBar(
        modifier = modifier,
        title = title,
        subtitle = subtitle,
        navigationIcon = navigationIcon,
        actions = actions,
        windowInsets = windowInsets,
        scrollBehavior = scrollBehavior,
        style = style,
        glassItems = false,
        content = content,
    )
}

// Hack: the option picker is UIKit's table on every touch platform, so its items are glass in Material's bar too.
@Suppress("LongParameterList")
@Composable
internal fun TopAppBar(
    title: (@Composable () -> Unit)?,
    subtitle: (@Composable () -> Unit)?,
    navigationIcon: TopAppBarItem?,
    actions: List<TopAppBarItem>,
    windowInsets: WindowInsets,
    scrollBehavior: TopAppBarScrollBehavior?,
    style: TopAppBarStyle,
    glassItems: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable TopAppBarContentScope.() -> Unit,
) {
    val barStyle = rememberStyle(::TopAppBarStyleScope, TopAppBarStyle.Adaptive then style)
    val contentScope = remember(scrollBehavior) { DefaultTopAppBarContentScope(scrollBehavior) }
    with(LocalTopAppBarOverride.current) {
        TopAppBarOverrideScope(
            title = title,
            subtitle = subtitle,
            modifier = modifier,
            navigationIcon = navigationIcon,
            actions = actions,
            windowInsets = windowInsets,
            scrollBehavior = scrollBehavior,
            style = barStyle,
            glassItems = glassItems,
            content = { contentScope.content() },
        ).TopAppBar()
    }
}

object TopAppBarDefaults {
    val windowInsets: WindowInsets
        @Composable get() {
            val chrome = windowChrome()
                ?: return WindowInsets.safeDrawing
                    .union(LocalNavigationBar.current.insets)
                    .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
            val start = chrome.start
            return WindowBandInsets(
                height = chrome.height,
                left = if (rtl) chrome.end else start,
                right = if (rtl) start else chrome.end,
            )
        }

    val primaryActionInBar: Boolean
        @Composable @ReadOnlyComposable
        get() = currentPlatform.isApple || mediaQueryInfo().isLaptop

    val editInBar: Boolean
        @Composable @ReadOnlyComposable
        get() = currentPlatform.isApple && !mediaQueryInfo().isLaptop
}

@Immutable
internal data class WindowBandInsets(
    val height: Int,
    val left: Int,
    val right: Int,
) : WindowInsets {
    override fun getLeft(
        density: Density,
        layoutDirection: LayoutDirection,
    ): Int = left

    override fun getTop(density: Density): Int = 0

    override fun getRight(
        density: Density,
        layoutDirection: LayoutDirection,
    ): Int = right

    override fun getBottom(density: Density): Int = 0
}

@Stable
sealed interface TopAppBarContentScope {
    fun Modifier.collapsible(): Modifier
}

private class DefaultTopAppBarContentScope(
    private val behavior: TopAppBarScrollBehavior?,
) : TopAppBarContentScope {
    override fun Modifier.collapsible(): Modifier =
        if (behavior == null) this else this then CollapsibleElement(behavior.state)
}

private class CollapsibleElement(
    private val state: TopAppBarState,
) : ModifierNodeElement<CollapsibleNode>() {
    override fun create(): CollapsibleNode = CollapsibleNode(state)

    override fun update(node: CollapsibleNode) {
        node.state = state
    }

    override fun equals(other: Any?): Boolean = other is CollapsibleElement && other.state === state

    override fun hashCode(): Int = state.hashCode()
}

private class CollapsibleNode(
    var state: TopAppBarState,
) : Modifier.Node(),
    LayoutModifierNode,
    DrawModifierNode {
    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult {
        val placeable = measurable.measure(constraints.copy(minHeight = 0))
        val full = placeable.height
        // Adapted from Material 3's TopAppBar: the limit is set while measuring, from the height the bar can lose.
        if (state.heightOffsetLimit != -full.toFloat()) state.heightOffsetLimit = -full.toFloat()
        val visible = (full + state.heightOffset).roundToInt().coerceIn(0, full)
        val shown = if (full > 0) visible.toFloat() / full else 1f
        return layout(placeable.width, visible) {
            placeable.placeWithLayer(0, (visible - full) / 2) {
                alpha = ((shown - COLLAPSE_FADE_END) / (1f - COLLAPSE_FADE_END)).coerceIn(0f, 1f)
            }
        }
    }

    override fun ContentDrawScope.draw() {
        clipRect { this@draw.drawContent() }
    }

    override fun onDetach() {
        state.heightOffsetLimit = 0f
        state.heightOffset = 0f
    }
}

internal interface TopAppBarOverride {
    @Composable
    fun TopAppBarOverrideScope.TopAppBar()
}

@Suppress("LongParameterList")
internal class TopAppBarOverrideScope(
    val title: (@Composable () -> Unit)?,
    val subtitle: (@Composable () -> Unit)?,
    val modifier: Modifier,
    val navigationIcon: TopAppBarItem?,
    val actions: List<TopAppBarItem>,
    val windowInsets: WindowInsets,
    val scrollBehavior: TopAppBarScrollBehavior?,
    val style: TopAppBarStyleScope,
    val glassItems: Boolean,
    val content: @Composable () -> Unit,
) {
    val hasHeader: Boolean
        get() = title != null || subtitle != null || navigationIcon != null || actions.isNotEmpty()

    val bandHeight: Int?
        get() = (windowInsets as? WindowBandInsets)?.height

    val insetsRowOnly: Boolean
        get() = bandHeight != null && hasHeader

    val rowModifier: Modifier
        get() = if (insetsRowOnly) Modifier.windowInsetsPadding(windowInsets) else Modifier
}

@Composable
internal fun TopAppBarOverrideScope.Bar(
    containerColor: Color,
    header: @Composable () -> Unit,
) {
    val insetTop = windowInsets.getTop(LocalDensity.current)
    Box(
        modifier
            .then(if (containerColor.isSpecified) Modifier.background(containerColor) else Modifier)
            .then(scrollBehavior?.let { Modifier.scrollEdgeEffect(it.edge, inset = insetTop) } ?: Modifier)
            // Adapted from Material 3's Surface: an empty pointerInput keeps a press on the bar from the content under it.
            .pointerInput(Unit) {}
            .then(if (bandHeight != null) Modifier.windowDragArea() else Modifier),
    ) {
        Column(if (insetsRowOnly) Modifier else Modifier.windowInsetsPadding(windowInsets)) {
            if (hasHeader) header()
            content()
        }
    }
}

internal object DefaultTopAppBarOverride : TopAppBarOverride {
    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Composable
    override fun TopAppBarOverrideScope.TopAppBar() {
        Bar(style.containerColor) {
            val colors = MaterialTopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                scrolledContainerColor = Color.Transparent,
                navigationIconContentColor = style.contentColor,
                titleContentColor = style.contentColor,
                actionIconContentColor = style.contentColor,
                subtitleContentColor = style.subtitleTextStyle.color,
            )
            val barTitle: @Composable () -> Unit = { ProvideTextStyle(style.titleTextStyle) { title?.invoke() } }
            val barNavigation: @Composable () -> Unit = { navigationIcon?.let { MaterialItem(it, glassItems) } }
            val barActions: @Composable RowScope.() -> Unit = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(style.actionGap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    actions.forEach { MaterialItem(it, glassItems) }
                }
            }
            val height = bandHeight?.let { with(LocalDensity.current) { it.toDp() } } ?: style.minHeight
            val subtitle = subtitle
            val titleAlignment = if (style.centeredTitle) Alignment.CenterHorizontally else Alignment.Start
            if (subtitle != null) {
                MaterialTopAppBar(
                    title = barTitle,
                    subtitle = { ProvideTextStyle(style.subtitleTextStyle, subtitle) },
                    modifier = rowModifier,
                    navigationIcon = barNavigation,
                    actions = barActions,
                    titleHorizontalAlignment = titleAlignment,
                    expandedHeight = height,
                    windowInsets = NoInsets,
                    colors = colors,
                )
            } else if (style.centeredTitle) {
                CenterAlignedTopAppBar(
                    title = barTitle,
                    modifier = rowModifier,
                    navigationIcon = barNavigation,
                    actions = barActions,
                    expandedHeight = height,
                    windowInsets = NoInsets,
                    colors = colors,
                )
            } else {
                MaterialTopAppBar(
                    title = barTitle,
                    modifier = rowModifier,
                    navigationIcon = barNavigation,
                    actions = barActions,
                    expandedHeight = height,
                    windowInsets = NoInsets,
                    colors = colors,
                )
            }
        }
    }
}

@Composable
private fun MaterialItem(
    item: TopAppBarItem,
    glass: Boolean,
) {
    val icon = item.icon
    when {
        icon == null -> TextButton(onClick = item.onClick, state = ButtonState.of(item.enabled)) { Text(item.label) }

        glass -> GlassIconButton(
            icon = icon,
            contentDescription = item.label,
            onClick = item.onClick,
            enabled = item.enabled,
            prominent = item.prominent,
        )

        else -> IconButton(
            icon = icon,
            contentDescription = item.label,
            onClick = item.onClick,
            enabled = item.enabled,
            style = if (item.prominent) ProminentIconButtonStyle else IconButtonStyle,
        )
    }
}

internal object AppleTopAppBarOverride : TopAppBarOverride {
    @Composable
    override fun TopAppBarOverrideScope.TopAppBar() {
        Bar(if (scrollBehavior != null) style.containerColor else Color.Unspecified) {
            val band = bandHeight
            val measurePolicy = remember(style, band) { TopAppBarMeasurePolicy(style, band) }
            val titleAlignment = if (style.centeredTitle) Alignment.CenterHorizontally else Alignment.Start
            val laptop = mediaQueryInfo().isLaptop
            val itemHeight = when {
                band != null -> BandItemHeight
                laptop -> LaptopItemHeight
                else -> TouchItemHeight
            }
            val touchTarget = when {
                band != null -> Dp.Unspecified
                style.contentHeight.isDpSpecified -> style.contentHeight
                else -> LocalMinimumInteractiveComponentSize.current
            }
            CompositionLocalProvider(
                LocalMinimumInteractiveComponentSize provides touchTarget,
                LocalTextStyle provides style.titleTextStyle,
            ) {
                Layout(
                    content = {
                        Box(Modifier.layoutId(TopAppBarSlot.Navigation)) {
                            navigationIcon?.let { TopAppBarItemButton(it, itemHeight) }
                        }
                        Column(
                            modifier = Modifier.layoutId(TopAppBarSlot.Title),
                            horizontalAlignment = titleAlignment,
                        ) {
                            title?.invoke()
                            val subtitle = subtitle
                            if (subtitle != null) {
                                CompositionLocalProvider(
                                    LocalTextStyle provides style.subtitleTextStyle,
                                    content = subtitle,
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.layoutId(TopAppBarSlot.Actions),
                            horizontalArrangement = Arrangement.spacedBy(
                                when {
                                    band != null -> BandGap
                                    laptop -> style.actionGap
                                    else -> GroupGap
                                },
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            with(LocalTopAppBarActionsOverride.current) {
                                TopAppBarActionsOverrideScope(
                                    items = actions,
                                    height = itemHeight,
                                    contentColor = style.contentColor,
                                    containerColor = style.actionContainerColor,
                                ).Actions()
                            }
                        }
                    },
                    modifier = rowModifier,
                    measurePolicy = measurePolicy,
                )
            }
        }
    }
}

internal interface TopAppBarActionsOverride {
    @Composable
    fun TopAppBarActionsOverrideScope.Actions()
}

internal class TopAppBarActionsOverrideScope(
    val items: List<TopAppBarItem>,
    val height: Dp,
    val contentColor: Color,
    val containerColor: Color,
) {
    val grouped: List<TopAppBarItem>
        get() = items.filter { it.icon != null && !it.prominent }

    val separate: List<TopAppBarItem>
        get() = items.filter { it.icon == null || it.prominent }
}

// Adapted from Telegram for iOS's header: the plain items share one capsule and the prominent one has its own.
internal object DefaultTopAppBarActionsOverride : TopAppBarActionsOverride {
    @Composable
    override fun TopAppBarActionsOverrideScope.Actions() {
        val grouped = grouped
        if (grouped.isNotEmpty()) {
            Row(
                Modifier.height(height).clip(CircleShape).background(containerColor),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                grouped.forEach { GroupedItem(it, height, contentColor) }
            }
        }
        separate.forEach { TopAppBarItemButton(it, height) }
    }
}

@Composable
internal fun TopAppBarItemButton(
    item: TopAppBarItem,
    height: Dp,
) {
    val icon = item.icon
    if (icon != null) {
        val style = remember(height) { IconButtonStyle { size(height) } }
        GlassIconButton(
            icon = icon,
            contentDescription = item.label,
            onClick = item.onClick,
            enabled = item.enabled,
            prominent = item.prominent,
            style = style,
        )
    } else {
        GlassButton(text = item.label, onClick = item.onClick, state = ButtonState.of(item.enabled))
    }
}

@Composable
private fun GroupedItem(
    item: TopAppBarItem,
    height: Dp,
    color: Color,
) {
    Box(
        Modifier
            .size(height)
            .clickable(
                interactionSource = null,
                indication = KotogramTheme.indication,
                enabled = item.enabled,
                role = Role.Button,
                onClick = item.onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        item.icon?.let { Icon(it, item.label, Modifier.size(GroupIconSize), tint = color) }
    }
}

internal val LocalTopAppBarActionsOverride: ProvidableCompositionLocal<TopAppBarActionsOverride> =
    staticCompositionLocalOf { DefaultTopAppBarActionsOverride }

private enum class TopAppBarSlot {
    Navigation,
    Title,
    Actions,
}

private class TopAppBarMeasurePolicy(
    private val style: TopAppBarStyleScope,
    private val bandHeight: Int?,
) : MeasurePolicy {
    override fun MeasureScope.measure(
        measurables: List<Measurable>,
        constraints: Constraints,
    ): MeasureResult {
        val centered = style.centeredTitle
        val width = constraints.maxWidth
        val padding = (if (bandHeight != null) BandGap else style.horizontalPadding).roundToPx()
        val gap = style.titleGap.roundToPx()
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val navigation = measurables.first { it.layoutId == TopAppBarSlot.Navigation }.measure(loose)
        val actions = measurables.first { it.layoutId == TopAppBarSlot.Actions }.measure(loose)
        val titleInset = if (bandHeight != null && !centered) BandTitleInset.roundToPx() else 0
        val navigationEnd = if (navigation.width > 0) padding + navigation.width + gap else padding + titleInset
        val actionsStart = if (actions.width > 0) width - padding - actions.width - gap else width - padding
        val titleWidth = if (centered) {
            width - 2 * maxOf(navigationEnd, width - actionsStart)
        } else {
            actionsStart - navigationEnd
        }
        val title = measurables.first { it.layoutId == TopAppBarSlot.Title }
            .measure(loose.copy(maxWidth = titleWidth.coerceAtLeast(0)))
        val height = bandHeight ?: constraints.constrainHeight(
            maxOf(style.minHeight.roundToPx(), navigation.height, actions.height, title.height),
        )
        val band = if (style.contentHeight.isDpSpecified) minOf(style.contentHeight.roundToPx(), height) else height
        return layout(width, height) {
            navigation.placeRelative(padding, (band - navigation.height) / 2)
            actions.placeRelative(width - padding - actions.width, (band - actions.height) / 2)
            val titleStart = if (centered) (width - title.width) / 2 else navigationEnd
            title.placeRelative(titleStart, (band - title.height) / 2)
        }
    }
}

internal val LocalTopAppBarOverride: ProvidableCompositionLocal<TopAppBarOverride> =
    staticCompositionLocalOf { DefaultTopAppBarOverride }

@PreviewKotogram
@Composable
private fun TopAppBarPreview() {
    TopAppBar(
        title = { Text("Country", maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = TopAppBarItem("Close", KotogramIcons.Close) {},
        actions = [TopAppBarItem("Search", KotogramIcons.Search) {}],
    )
}

@PreviewKotogramLaptop
@Composable
private fun TopAppBarLaptopPreview() = TopAppBarPreview()

private val NoInsets = WindowInsets(0, 0, 0, 0)

// Adapted from AppKit's unified toolbar, measured on macOS 26 (docs/research/macos-title-bar.md): buttons of 36, 8 apart, the title 20 after the controls.
private val BandGap = 8.dp
private val BandTitleInset = 20.dp
private val BandItemHeight = 36.dp
private val LaptopItemHeight = 32.dp
private val TouchItemHeight = 44.dp
private val GroupGap = 12.dp
private val GroupIconSize = 24.dp
private const val COLLAPSE_FADE_END = 0.4f

@Suppress("MagicNumber")
fun interface TopAppBarStyle : ComponentStyle<TopAppBarStyleScope> {
    companion object : TopAppBarStyle {
        override fun TopAppBarStyleScope.applyStyle() {}

        val Default = TopAppBarStyle {
            val apple = currentPlatform.isApple
            centeredTitle(apple)
            minHeight(if (apple) 54.dp else 64.dp)
            if (apple) contentHeight(44.dp)
            horizontalPadding(if (apple) 20.dp else 4.dp)
            titleGap(8.dp)
            actionGap(8.dp)
            containerColor(theme.colors.surface)
            contentColor(theme.colors.onSurface)
            titleTextStyle(theme.typography.titleLarge.merge(color = theme.colors.onSurface))
            subtitleTextStyle(theme.typography.labelMedium.merge(color = theme.colors.onSurfaceVariant))
            actionContainerColor(theme.colors.surfaceContainerHigh)
        }

        val Adaptive = Default then TopAppBarStyle {
            laptop {
                minHeight(44.dp)
                contentHeight(Dp.Unspecified)
                if (currentPlatform.isApple) horizontalPadding(10.dp)
                actionGap(4.dp)
            }
        }
    }
}

infix fun TopAppBarStyle.then(other: TopAppBarStyle): TopAppBarStyle = when {
    other === TopAppBarStyle -> this

    this === TopAppBarStyle -> other

    else -> TopAppBarStyle {
        with(this@then) { applyStyle() }
        with(other) { applyStyle() }
    }
}

@Suppress("TooManyFunctions")
class TopAppBarStyleScope(
    val theme: KotogramTheme.Values,
    override val mediaQueryInfo: MediaQueryInfo,
) : AdaptiveStyleScope<TopAppBarStyleScope>,
    StyleResolver by DefaultStyleResolver() {

    var centeredTitle: Boolean = false
        private set

    var minHeight: Dp = Dp.Unspecified
        private set

    var contentHeight: Dp = Dp.Unspecified
        private set

    var horizontalPadding: Dp = Dp.Unspecified
        private set

    var titleGap: Dp = Dp.Unspecified
        private set

    var actionGap: Dp = Dp.Unspecified
        private set

    var containerColor: Color = Color.Unspecified
        private set

    var contentColor: Color = Color.Unspecified
        private set

    var titleTextStyle: TextStyle = TextStyle.Default
        private set

    var subtitleTextStyle: TextStyle = TextStyle.Default
        private set

    var actionContainerColor: Color = Color.Unspecified
        private set

    fun centeredTitle(centered: Boolean) {
        centeredTitle = centered
    }

    fun minHeight(height: Dp) {
        minHeight = height
    }

    fun contentHeight(height: Dp) {
        contentHeight = height
    }

    fun horizontalPadding(padding: Dp) {
        horizontalPadding = padding
    }

    fun titleGap(gap: Dp) {
        titleGap = gap
    }

    fun actionGap(gap: Dp) {
        actionGap = gap
    }

    fun containerColor(color: Color) {
        containerColor = color
    }

    fun contentColor(color: Color) {
        contentColor = color
    }

    fun titleTextStyle(style: TextStyle) {
        titleTextStyle = style
    }

    fun subtitleTextStyle(style: TextStyle) {
        subtitleTextStyle = style
    }

    fun actionContainerColor(color: Color) {
        actionContainerColor = color
    }
}
