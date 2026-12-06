@file:OptIn(ExperimentalFoundationStyleApi::class)

package com.xbot.kotogram.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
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
import com.xbot.kotogram.core.designsystem.extensions.isDark
import com.xbot.kotogram.core.designsystem.icon.KotogramIcons
import com.xbot.kotogram.core.designsystem.style.AdaptiveStyleScope
import com.xbot.kotogram.core.designsystem.style.ComponentStyle
import com.xbot.kotogram.core.designsystem.style.DefaultStyleResolver
import com.xbot.kotogram.core.designsystem.style.MediaQueryInfo
import com.xbot.kotogram.core.designsystem.style.StyleResolver
import com.xbot.kotogram.core.designsystem.style.mediaQueryInfo
import com.xbot.kotogram.core.designsystem.style.rememberStyle
import com.xbot.kotogram.core.designsystem.theme.currentPlatform
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import kotlin.math.roundToInt
import androidx.compose.ui.unit.isSpecified as isDpSpecified

@Composable
fun TopBar(
    modifier: Modifier = Modifier,
    title: (@Composable () -> Unit)? = null,
    subtitle: (@Composable () -> Unit)? = null,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: TopBarActionScope.() -> Unit = {},
    windowInsets: WindowInsets = TopBarDefaults.windowInsets,
    scrollBehavior: TopBarScrollBehavior? = null,
    style: TopBarStyle = TopBarStyle,
    content: @Composable TopBarContentScope.() -> Unit = {},
) {
    val barStyle = rememberStyle(::TopBarStyleScope, TopBarStyle.Adaptive then style)
    val items by rememberTopBarActions(actions)
    val contentScope = remember(scrollBehavior) { DefaultTopBarContentScope(scrollBehavior) }
    with(LocalTopBarOverride.current) {
        TopBarOverrideScope(
            title = title,
            subtitle = subtitle,
            modifier = modifier,
            navigationIcon = navigationIcon,
            actions = items,
            windowInsets = windowInsets,
            scrollBehavior = scrollBehavior,
            style = barStyle,
            content = { contentScope.content() },
        ).TopBar()
    }
}

object TopBarDefaults {
    val windowInsets: WindowInsets
        @Composable get() {
            val chrome = windowChrome()
                ?: return WindowInsets.safeDrawing
                    .union(LocalNavigationSuite.current.insets)
                    .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
            val start = if (LocalNavigationSuite.current.coversWindowControls) 0 else chrome.start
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
sealed interface TopBarContentScope {
    fun Modifier.collapsible(): Modifier
}

private class DefaultTopBarContentScope(
    private val behavior: TopBarScrollBehavior?,
) : TopBarContentScope {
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

internal interface TopBarOverride {
    @Composable
    fun TopBarOverrideScope.TopBar()
}

@Suppress("LongParameterList")
internal class TopBarOverrideScope(
    val title: (@Composable () -> Unit)?,
    val subtitle: (@Composable () -> Unit)?,
    val modifier: Modifier,
    val navigationIcon: (@Composable () -> Unit)?,
    val actions: List<TopBarAction>,
    val windowInsets: WindowInsets,
    val scrollBehavior: TopBarScrollBehavior?,
    val style: TopBarStyleScope,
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
private fun TopBarOverrideScope.Bar(
    containerColor: Color,
    header: @Composable () -> Unit,
) {
    val insetTop = windowInsets.getTop(LocalDensity.current)
    Box(
        modifier
            .then(if (containerColor.isSpecified) Modifier.background(containerColor) else Modifier)
            // Adapted from Material 3's Surface: an empty pointerInput keeps a press on the bar from the content under it.
            .pointerInput(Unit) {}
            .then(if (bandHeight != null) Modifier.windowDragArea() else Modifier),
    ) {
        scrollBehavior?.let { behavior ->
            val overlapped by remember(behavior) { derivedStateOf { behavior.isContentUnderBar } }
            ScrollEdgeEffect(
                haze = behavior.haze,
                edge = ScrollEdge.Top,
                visible = overlapped,
                inset = insetTop,
                style = remember(style) { style.scrollEdgeEffectStyle() },
                modifier = Modifier.matchParentSize(),
            )
        }
        Column(if (insetsRowOnly) Modifier else Modifier.windowInsetsPadding(windowInsets)) {
            if (hasHeader) header()
            content()
        }
    }
}

internal object DefaultTopBarOverride : TopBarOverride {
    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Composable
    override fun TopBarOverrideScope.TopBar() {
        Bar(if (scrollBehavior == null) style.containerColor else Color.Transparent) {
            val colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                scrolledContainerColor = Color.Transparent,
                navigationIconContentColor = style.contentColor,
                titleContentColor = style.contentColor,
                actionIconContentColor = style.contentColor,
                subtitleContentColor = style.subtitleTextStyle.color,
            )
            val barTitle: @Composable () -> Unit = { ProvideTextStyle(style.titleTextStyle) { title?.invoke() } }
            val barNavigation: @Composable () -> Unit = { navigationIcon?.invoke() }
            val barActions: @Composable RowScope.() -> Unit = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(style.actionGap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    actions.forEach { action ->
                        when (action) {
                            is TopBarAction.Icon -> IconButton(
                                icon = action.icon,
                                contentDescription = action.label,
                                onClick = action.onClick,
                                enabled = action.enabled,
                                style = if (action.prominent) ProminentIconButtonStyle else IconButtonStyle,
                            )

                            is TopBarAction.Custom -> action.content()
                        }
                    }
                }
            }
            val height = bandHeight?.let { with(LocalDensity.current) { it.toDp() } } ?: style.minHeight
            val subtitle = subtitle
            val titleAlignment = if (style.centeredTitle) Alignment.CenterHorizontally else Alignment.Start
            if (subtitle != null) {
                TopAppBar(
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
                TopAppBar(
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

internal object AppleTopBarOverride : TopBarOverride {
    @Composable
    override fun TopBarOverrideScope.TopBar() {
        Bar(Color.Unspecified) {
            val band = bandHeight
            val measurePolicy = remember(style, band) { TopBarMeasurePolicy(style, band) }
            val titleAlignment = if (style.centeredTitle) Alignment.CenterHorizontally else Alignment.Start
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
                        Box(Modifier.layoutId(TopBarSlot.Navigation)) { navigationIcon?.invoke() }
                        Column(
                            modifier = Modifier.layoutId(TopBarSlot.Title),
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
                        val laptop = mediaQueryInfo().isLaptop
                        val gap = when {
                            band != null -> BandGap
                            laptop -> style.actionGap
                            else -> GroupGap
                        }
                        Row(
                            modifier = Modifier.layoutId(TopBarSlot.Actions),
                            horizontalArrangement = Arrangement.spacedBy(gap),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (laptop) GlassActions(inBand = band != null) else GroupedActions()
                        }
                    },
                    modifier = rowModifier,
                    measurePolicy = measurePolicy,
                )
            }
        }
    }
}

@Composable
private fun TopBarOverrideScope.GlassActions(inBand: Boolean) {
    val size = if (inBand) BandButtonStyle else IconButtonStyle
    actions.forEach { action ->
        when (action) {
            is TopBarAction.Icon -> GlassIconButton(
                icon = action.icon,
                contentDescription = action.label,
                onClick = action.onClick,
                enabled = action.enabled,
                prominent = action.prominent,
                style = size,
            )

            is TopBarAction.Custom -> action.content()
        }
    }
}

// Adapted from Telegram for iOS's header: the plain items share one capsule and the prominent one has its own.
@Composable
private fun TopBarOverrideScope.GroupedActions() {
    val plain = actions.filterIsInstance<TopBarAction.Icon>().filterNot { it.prominent }
    if (plain.isNotEmpty()) {
        Row(
            Modifier.height(GroupHeight).clip(CircleShape).background(style.actionContainerColor),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            plain.forEach { GroupedAction(it, style.contentColor) }
        }
    }
    actions.forEach { action ->
        when (action) {
            is TopBarAction.Icon -> if (action.prominent) {
                Box(Modifier.clip(CircleShape).background(KotogramTheme.colors.primary)) {
                    GroupedAction(action, KotogramTheme.colors.onPrimary)
                }
            }

            is TopBarAction.Custom -> action.content()
        }
    }
}

@Composable
private fun GroupedAction(
    action: TopBarAction.Icon,
    color: Color,
) {
    Box(
        Modifier
            .size(GroupHeight)
            .clickable(
                interactionSource = null,
                indication = KotogramTheme.indication,
                enabled = action.enabled,
                role = Role.Button,
                onClick = action.onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(action.icon, action.label, Modifier.size(GroupIconSize), tint = color)
    }
}

private enum class TopBarSlot {
    Navigation,
    Title,
    Actions,
}

private class TopBarMeasurePolicy(
    private val style: TopBarStyleScope,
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
        val navigation = measurables.first { it.layoutId == TopBarSlot.Navigation }.measure(loose)
        val actions = measurables.first { it.layoutId == TopBarSlot.Actions }.measure(loose)
        val titleInset = if (bandHeight != null && !centered) BandTitleInset.roundToPx() else 0
        val navigationEnd = if (navigation.width > 0) padding + navigation.width + gap else padding + titleInset
        val actionsStart = if (actions.width > 0) width - padding - actions.width - gap else width - padding
        val titleWidth = if (centered) {
            width - 2 * maxOf(navigationEnd, width - actionsStart)
        } else {
            actionsStart - navigationEnd
        }
        val title = measurables.first { it.layoutId == TopBarSlot.Title }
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

internal val LocalTopBarOverride: ProvidableCompositionLocal<TopBarOverride> =
    staticCompositionLocalOf { DefaultTopBarOverride }

@PreviewKotogram
@Composable
private fun TopBarPreview() {
    TopBar(
        title = { Text("Country", maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = { IconButton(KotogramIcons.Close, contentDescription = null, onClick = {}) },
        actions = { clickableItem(onClick = {}, icon = KotogramIcons.Search, label = "Search") },
    )
}

@PreviewKotogramLaptop
@Composable
private fun TopBarLaptopPreview() = TopBarPreview()

private val NoInsets = WindowInsets(0, 0, 0, 0)

// Adapted from AppKit's unified toolbar, measured on macOS 26 (docs/research/macos-title-bar.md): buttons of 36, 8 apart, the title 20 after the controls.
private val BandGap = 8.dp
private val BandTitleInset = 20.dp
private val BandButtonStyle = IconButtonStyle { size(36.dp) }

private val GroupHeight = 44.dp
private val GroupGap = 12.dp
private val GroupIconSize = 24.dp
private const val COLLAPSE_FADE_END = 0.4f

@Suppress("MagicNumber")
fun interface TopBarStyle : ComponentStyle<TopBarStyleScope> {
    companion object : TopBarStyle {
        override fun TopBarStyleScope.applyStyle() {}

        val Default = TopBarStyle {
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
            edgeBlurRadius(15.dp)
            edgeBlurLead(16.dp)
            edgeTintAlpha(if (theme.colors.surface.isDark()) 0.6f else 0.5f)
            edgeHairlineColor(theme.colors.onSurface.copy(alpha = 0.1f))
            edgeFadeSpec(tween(200))
        }

        val Adaptive = Default then TopBarStyle {
            laptop {
                minHeight(44.dp)
                contentHeight(Dp.Unspecified)
                if (currentPlatform.isApple) horizontalPadding(10.dp)
                actionGap(4.dp)
            }
        }
    }
}

infix fun TopBarStyle.then(other: TopBarStyle): TopBarStyle = when {
    other === TopBarStyle -> this

    this === TopBarStyle -> other

    else -> TopBarStyle {
        with(this@then) { applyStyle() }
        with(other) { applyStyle() }
    }
}

@Suppress("TooManyFunctions")
class TopBarStyleScope(
    val theme: KotogramTheme.Values,
    override val mediaQueryInfo: MediaQueryInfo,
) : AdaptiveStyleScope<TopBarStyleScope>,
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

    var edgeBlurRadius: Dp = Dp.Unspecified
        private set

    var edgeBlurLead: Dp = Dp.Unspecified
        private set

    var edgeTintAlpha: Float = 0f
        private set

    var edgeHairlineColor: Color = Color.Unspecified
        private set

    var edgeFadeSpec: FiniteAnimationSpec<Float> = snap()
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

    fun edgeBlurRadius(radius: Dp) {
        edgeBlurRadius = radius
    }

    fun edgeBlurLead(lead: Dp) {
        edgeBlurLead = lead
    }

    fun edgeTintAlpha(alpha: Float) {
        edgeTintAlpha = alpha
    }

    fun edgeHairlineColor(color: Color) {
        edgeHairlineColor = color
    }

    fun edgeFadeSpec(spec: FiniteAnimationSpec<Float>) {
        edgeFadeSpec = spec
    }
}
