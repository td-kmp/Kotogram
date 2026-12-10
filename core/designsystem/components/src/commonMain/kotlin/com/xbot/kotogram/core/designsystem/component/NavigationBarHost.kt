package com.xbot.kotogram.core.designsystem.component

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.zIndex
import dev.chrisbanes.haze.hazeSource
import kotlin.math.roundToInt

// Adapted from Calf's AdaptiveScaffold: the bar comes as a slot, and the bar itself reports what it takes from the content.
@Composable
fun NavigationBarHost(
    bar: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    with(LocalNavigationBarHostOverride.current) { Host(bar, content) }
}

@Composable
fun NavigationBarLayout(
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    content: @Composable () -> Unit,
) {
    with(LocalNavigationBarHostOverride.current) { Layout(visible, modifier, content) }
}

// Adapted from UIKit's setContentScrollView(_:for:): the list of a tab's root, whose end the navigation bar's edge follows.
fun Modifier.navigationBarScrollSource(content: ScrollableState): Modifier =
    this then NavigationBarScrollSourceElement(content)

@Stable
class NavigationBarInfo internal constructor(
    val insets: WindowInsets = NoBarInsets,
    val search: NavigationBarSearch? = null,
    internal val slot: NavigationBarSlot? = null,
)

val LocalNavigationBar: ProvidableCompositionLocal<NavigationBarInfo> = compositionLocalOf { NavigationBarInfo() }

// Adapted from Calf's LocalIosTabBarPadding: the host tells its bar whether a tab's root shows it and the edge of the content under it; the bar tells the host the insets it takes and the search it shows.
@Stable
internal class NavigationBarSlot(
    isShown: Boolean = true,
    val edge: ScrollEdgeState? = null,
) {
    var isShown: Boolean by mutableStateOf(isShown)
    var takenInsets: WindowInsets by mutableStateOf(NoBarInsets)
    var search: NavigationBarSearch? by mutableStateOf(null)

    val insets: WindowInsets = object : WindowInsets {
        override fun getLeft(
            density: Density,
            layoutDirection: LayoutDirection,
        ): Int = takenInsets.getLeft(density, layoutDirection)

        override fun getTop(density: Density): Int = takenInsets.getTop(density)

        override fun getRight(
            density: Density,
            layoutDirection: LayoutDirection,
        ): Int = takenInsets.getRight(density, layoutDirection)

        override fun getBottom(density: Density): Int = takenInsets.getBottom(density)
    }
}

internal val LocalNavigationBarSlot: ProvidableCompositionLocal<NavigationBarSlot?> = staticCompositionLocalOf { null }

internal interface NavigationBarHostOverride {
    @Composable
    fun Host(
        bar: @Composable () -> Unit,
        content: @Composable () -> Unit,
    )

    @Composable
    fun Layout(
        visible: Boolean,
        modifier: Modifier,
        content: @Composable () -> Unit,
    )
}

internal object DefaultNavigationBarHostOverride : NavigationBarHostOverride {
    @Composable
    override fun Host(
        bar: @Composable () -> Unit,
        content: @Composable () -> Unit,
    ) {
        CompositionLocalProvider(LocalDockedBar provides bar, content = content)
    }

    @Composable
    override fun Layout(
        visible: Boolean,
        modifier: Modifier,
        content: @Composable () -> Unit,
    ) {
        val bar = LocalDockedBar.current
        val edge = rememberScrollEdgeState(ScrollEdge.Bottom)
        val slot = remember(edge) { NavigationBarSlot(edge = edge) }
        val info = remember(slot) { NavigationBarInfo(insets = slot.insets, slot = slot) }
        Layout(
            contents = [
                {
                    Box(Modifier.hazeSource(edge.haze)) {
                        CompositionLocalProvider(LocalNavigationBar provides info, content = content)
                    }
                },
                { if (bar != null) CompositionLocalProvider(LocalNavigationBarSlot provides slot, content = bar) },
            ],
            modifier = modifier,
        ) { measurables, constraints ->
            // Adapted from Material 3's Scaffold: the bar is measured first, and its height is written before the content reads it.
            val bars = measurables[1].map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
            slot.takenInsets = WindowInsets(bottom = bars.maxOfOrNull { it.height } ?: 0)
            val contents = measurables[0].map { it.measure(constraints) }
            val width = if (constraints.hasBoundedWidth) constraints.maxWidth else contents.maxOfOrNull { it.width }
                ?: 0
            val height = if (constraints.hasBoundedHeight) constraints.maxHeight else contents.maxOfOrNull { it.height }
                ?: 0
            layout(width, height) {
                contents.forEach { it.place(0, 0) }
                bars.forEach { it.place(0, height - it.height) }
            }
        }
    }
}

internal object FloatingNavigationBarHostOverride : NavigationBarHostOverride {
    @Composable
    override fun Host(
        bar: @Composable () -> Unit,
        content: @Composable () -> Unit,
    ) {
        val roots = remember { FloatingBarRoots() }
        Box(Modifier.onPlaced { roots.host = it }) {
            // Hack: composed before the roots, so they read what it reports in the same pass; the zIndex draws it over them.
            Box(Modifier.zIndex(1f).overRoot(roots)) {
                CompositionLocalProvider(LocalNavigationBarSlot provides roots.slot, content = bar)
            }
            CompositionLocalProvider(LocalFloatingBarRoots provides roots, content = content)
        }
    }

    @Composable
    override fun Layout(
        visible: Boolean,
        modifier: Modifier,
        content: @Composable () -> Unit,
    ) {
        val roots = LocalFloatingBarRoots.current
        val root = remember { FloatingBarRoot() }
        DisposableEffect(roots, root, visible) {
            if (visible) roots?.place(root) else roots?.release(root)
            onDispose { roots?.release(root) }
        }
        val search = roots?.slot?.search
        val info = remember(roots, search) { NavigationBarInfo(roots?.slot?.insets ?: NoBarInsets, search) }
        Box(
            modifier.onPlaced {
                root.coordinates = it
                if (visible) roots?.place(root)
            },
        ) {
            CompositionLocalProvider(LocalNavigationBar provides info, content = content)
        }
    }
}

internal val LocalNavigationBarHostOverride: ProvidableCompositionLocal<NavigationBarHostOverride> =
    staticCompositionLocalOf { DefaultNavigationBarHostOverride }

internal val NoBarInsets: WindowInsets = WindowInsets(0)

private class FloatingBarRoot {
    var coordinates: LayoutCoordinates? = null
}

private class FloatingBarRoots {
    val slot = NavigationBarSlot(isShown = false)
    var host: LayoutCoordinates? = null
    private var owner: FloatingBarRoot? = null
    private var placed: Rect? = null
    private var version by mutableIntStateOf(0)

    fun place(root: FloatingBarRoot) {
        owner = root
        slot.isShown = true
        val bounds = measure() ?: return
        if (bounds != placed) {
            placed = bounds
            version += 1
        }
    }

    fun release(root: FloatingBarRoot) {
        if (owner !== root) return
        owner = null
        slot.isShown = false
    }

    fun bounds(): Rect? {
        version
        return measure() ?: placed
    }

    private fun measure(): Rect? {
        val host = host?.takeIf { it.isAttached }
        val root = owner?.coordinates?.takeIf { it.isAttached }
        return if (host != null && root != null) host.localBoundingBoxOf(root, clipBounds = false) else null
    }
}

private fun Modifier.overRoot(roots: FloatingBarRoots): Modifier = layout { measurable, constraints ->
    val root = roots.bounds() ?: return@layout layout(0, 0) {}
    val placeable = measurable.measure(
        Constraints(maxWidth = root.width.roundToInt(), maxHeight = root.height.roundToInt()),
    )
    layout(constraints.maxWidth, constraints.maxHeight) {
        placeable.place(
            x = (root.left + (root.width - placeable.width) / 2).roundToInt(),
            y = (root.bottom - placeable.height).roundToInt(),
        )
    }
}

private class NavigationBarScrollSourceElement(
    private val content: ScrollableState,
) : ModifierNodeElement<ScrollEdgeLinkNode>() {
    override fun create(): ScrollEdgeLinkNode = ScrollEdgeLinkNode(ResolveNavigationBarEdge, content)

    override fun update(node: ScrollEdgeLinkNode) {
        node.update(ResolveNavigationBarEdge, content)
    }

    override fun equals(other: Any?): Boolean = other is NavigationBarScrollSourceElement && other.content === content

    override fun hashCode(): Int = content.hashCode()
}

private val ResolveNavigationBarEdge: ScrollEdgeLinkNode.() -> ScrollEdgeState? =
    { currentValueOf(LocalNavigationBar).slot?.edge }

private val LocalDockedBar = compositionLocalOf<(@Composable () -> Unit)?> { null }

private val LocalFloatingBarRoots = staticCompositionLocalOf<FloatingBarRoots?> { null }
