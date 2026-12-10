package com.xbot.kotogram.core.designsystem.component.platform

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.appkit.MacNavigationBar
import com.xbot.kotogram.core.designsystem.component.LocalNavigationBarSlot
import com.xbot.kotogram.core.designsystem.component.NavigationBarOverride
import com.xbot.kotogram.core.designsystem.component.NavigationBarOverrideScope
import com.xbot.kotogram.core.designsystem.component.NoBarInsets
import com.xbot.kotogram.core.designsystem.extensions.isDark
import com.xbot.kotogram.core.designsystem.extensions.toPng
import dev.nucleusframework.window.tao.NativeView
import dev.nucleusframework.window.tao.nucleusNsPlatformView

// Adapted from Telegram for macOS's main.tabbar.loom: a glass capsule 16 over the bottom of a tab's root, over a fade of the background.
internal object MacNavigationBarOverride : NavigationBarOverride {
    @Composable
    override fun NavigationBarOverrideScope.NavigationBar() {
        val slot = LocalNavigationBarSlot.current
        slot?.takenInsets = if (selectsItem) TakenInsets else NoBarInsets
        val shown = selectsItem && slot?.isShown != false
        val fade = rememberFade(KotogramTheme.colors.surface)
        val count = items.size
        Layout(
            content = {
                Box(Modifier.background(fade))
                GlassBar()
            },
            // Hack: Nucleus hides an overlay that a clip leaves nothing of, while one left unplaced stays where it was drawn.
            modifier = modifier.clipToBounds(),
        ) { measurables, constraints ->
            val side = BarSide.roundToPx()
            val hug = (SlotWidth * count + BarInset * 2).roundToPx()
            val width = if (constraints.hasBoundedWidth) constraints.maxWidth else hug + side * 2
            val height = FadeHeight.roundToPx().coerceAtMost(constraints.maxHeight)
            val barWidth = minOf(hug, BarMaxWidth.roundToPx(), width - side * 2).coerceAtLeast(0)
            val barHeight = BarHeight.roundToPx()
            val fadePlaceable = measurables[0].measure(Constraints.fixed(width, height))
            val barPlaceable = measurables[1].measure(Constraints.fixed(barWidth, barHeight))
            layout(if (shown) width else 0, if (shown) height else 0) {
                fadePlaceable.place(0, 0)
                barPlaceable.place((width - barWidth) / 2, height - BarMargin.roundToPx() - barHeight)
            }
        }
    }
}

@Composable
private fun NavigationBarOverrideScope.GlassBar(modifier: Modifier = Modifier) {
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
private val TakenInsets = WindowInsets(bottom = BarHeight + BarMargin)
private const val TINT_ALPHA = 0.15f
private const val SELECTION_ALPHA = 0.08f
private const val FADE_ALPHA = 0.6f
private const val FADE_FALLOFF = 60f
private const val FADE_STEPS = 32
