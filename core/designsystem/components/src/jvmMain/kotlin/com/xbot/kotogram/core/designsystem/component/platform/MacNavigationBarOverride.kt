package com.xbot.kotogram.core.designsystem.component.platform

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.appkit.MacNavigationBar
import com.xbot.kotogram.core.designsystem.component.LocalNavigationBar
import com.xbot.kotogram.core.designsystem.component.NavigationBarInfo
import com.xbot.kotogram.core.designsystem.component.NavigationBarModel
import com.xbot.kotogram.core.designsystem.component.NavigationBarOverride
import com.xbot.kotogram.core.designsystem.extensions.isDark
import com.xbot.kotogram.core.designsystem.extensions.toPng
import dev.nucleusframework.window.tao.NativeView
import dev.nucleusframework.window.tao.nucleusNsPlatformView
import kotlin.math.roundToInt

// Adapted from Telegram for macOS's main.tabbar.loom: a glass capsule 16 over the bottom of a tab's root, over a fade of the background; one bar for every tab, so its lens travels when the tab changes.
internal object MacNavigationBarOverride : NavigationBarOverride {
    @Composable
    override fun NavigationBarModel.Host(content: @Composable () -> Unit) {
        val slots = remember { BarSlots() }
        Box(Modifier.onPlaced { slots.host = it }) {
            CompositionLocalProvider(LocalMacBarSlots provides slots, content = content)
            GlassBar(Modifier.barPlacement(slots, items.size))
        }
    }

    @Composable
    override fun NavigationBarModel.Layout(
        visible: Boolean,
        modifier: Modifier,
        content: @Composable () -> Unit,
    ) {
        val shown = items.any { it.key == selected }
        val inset = with(LocalDensity.current) { (BarHeight + BarMargin).roundToPx() }
        val info = remember(shown, inset) { NavigationBarInfo(insets = WindowInsets(bottom = if (shown) inset else 0)) }
        val fade = rememberFade(KotogramTheme.colors.surface)
        val slots = LocalMacBarSlots.current
        val slot = remember { Any() }
        val placing = visible && shown
        DisposableEffect(slots, slot, placing) {
            if (!placing) slots.release(slot)
            onDispose { slots.release(slot) }
        }
        Box(modifier.onPlaced { if (placing) slots.place(slot, it) }) {
            CompositionLocalProvider(LocalNavigationBar provides info, content = content)
            if (shown) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(FadeHeight).background(fade))
        }
    }
}

@Composable
private fun NavigationBarModel.GlassBar(modifier: Modifier = Modifier) {
    val bar = remember { MacNavigationBar() }
    val currentItems by rememberUpdatedState(items)
    val currentOnSelect by rememberUpdatedState(onSelect)
    LaunchedEffect(bar) {
        bar.selections().collect { index -> currentItems.getOrNull(index)?.let { currentOnSelect(it.key) } }
    }
    val pngs = items.map { item ->
        key(item.icon) {
            val bitmap = rememberIconBitmap(item.icon, IconSize, Color.Black)
            remember(bitmap) { bitmap.toPng() }
        }
    }
    val colors = KotogramTheme.colors
    val dark = colors.surface.isDark()
    val selectedIndex = items.indexOfFirst { it.key == selected }
    NativeView(
        factory = { nucleusNsPlatformView(handle = { bar.viewHandle }, onDispose = bar::close) },
        modifier = modifier,
        update = {
            bar.isDark = dark
            bar.setColors(
                accent = colors.primary.toArgb(),
                text = colors.onSurface.toArgb(),
                tint = colors.surface.copy(alpha = TINT_ALPHA).toArgb(),
                selection = colors.onSurface.copy(alpha = SELECTION_ALPHA).toArgb(),
            )
            bar.setItemCount(items.size)
            items.forEachIndexed { index, item ->
                bar.setItem(
                    index = index,
                    png = pngs[index] ?: ByteArray(0),
                    points = IconSize.value.toDouble(),
                    label = item.label,
                    badge = item.badge.orEmpty(),
                    badgeColor = (if (item.mutedBadge) colors.outline else colors.error).toArgb(),
                )
            }
            bar.selectedIndex = selectedIndex
        },
        placedAsOverlay = true,
    )
}

private fun Modifier.barPlacement(
    slots: BarSlots,
    count: Int,
): Modifier = layout { measurable, constraints ->
    val root = slots.bounds() ?: return@layout layout(0, 0) {}
    val hug = (SlotWidth * count + BarInset * 2).toPx()
    val width = minOf(hug, BarMaxWidth.toPx(), root.width - BarSide.toPx() * 2).coerceAtLeast(0f).roundToInt()
    val height = BarHeight.roundToPx()
    val placeable = measurable.measure(Constraints.fixed(width, height))
    layout(constraints.maxWidth, constraints.maxHeight) {
        placeable.place(
            x = (root.left + (root.width - width) / 2).roundToInt(),
            y = (root.bottom - BarMargin.toPx() - height).roundToInt(),
        )
    }
}

private class BarSlots {
    var host: LayoutCoordinates? = null
    private var owner: Any? = null
    private var root: LayoutCoordinates? = null
    private var placed: Rect? = null
    private var version by mutableIntStateOf(0)

    fun place(
        slot: Any,
        coordinates: LayoutCoordinates,
    ) {
        owner = slot
        root = coordinates
        val bounds = measure()
        if (bounds != placed) {
            placed = bounds
            version += 1
        }
    }

    fun release(slot: Any) {
        if (owner !== slot) return
        owner = null
        root = null
        placed = null
        version += 1
    }

    fun bounds(): Rect? {
        version
        return measure()
    }

    private fun measure(): Rect? {
        val host = host?.takeIf { it.isAttached }
        val root = root?.takeIf { it.isAttached }
        return if (host != null && root != null) host.localBoundingBoxOf(root, clipBounds = false) else null
    }
}

private val LocalMacBarSlots = staticCompositionLocalOf { BarSlots() }

// Copied from Telegram for macOS's main.tabbar.loom: the background at 0.6 under the bar, falling off over its last 60 points by smootherstep.
@Composable
private fun rememberFade(color: Color): Brush = remember(color) {
    val solid = 1f - FADE_FALLOFF / FadeHeight.value
    val stops = (0..FADE_STEPS).map { step ->
        val t = step.toFloat() / FADE_STEPS
        val alpha = FADE_ALPHA * (1 - t * t * t * (t * (6 * t - 15) + 10))
        (1f - (solid + (1f - solid) * t)) to color.copy(alpha = alpha)
    }
    Brush.verticalGradient(*(stops.reversed() + (1f to color.copy(alpha = FADE_ALPHA))).toTypedArray())
}

private val BarHeight = 48.dp
private val BarMargin = 16.dp
private val BarSide = 20.dp
private val BarInset = 4.dp
private val BarMaxWidth = 500.dp

// Adapted from Telegram for macOS's bar as measured on 2026-12-10: 121 px a slot at 2x.
private val SlotWidth = 60.dp
private val FadeHeight = BarHeight + BarMargin + 24.dp
private val IconSize = 26.dp
private const val TINT_ALPHA = 0.15f
private const val SELECTION_ALPHA = 0.08f
private const val FADE_ALPHA = 0.6f
private const val FADE_FALLOFF = 60f
private const val FADE_STEPS = 32
