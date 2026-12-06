@file:OptIn(ExperimentalFoundationStyleApi::class)

package com.xbot.kotogram.core.designsystem.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.style.CustomStyle
import androidx.compose.foundation.style.ExperimentalFoundationStyleApi
import androidx.compose.foundation.style.StyleResolver
import androidx.compose.foundation.style.StyleScope
import androidx.compose.foundation.style.stylePropertyOf
import androidx.compose.foundation.style.styleResolver
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.xbot.kotogram.core.designsystem.style.rememberStyleResolver
import com.xbot.kotogram.core.designsystem.style.theme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.ui.graphics.lerp as lerpColor

@Composable
fun ScrollIndicator(
    state: LazyListState,
    modifier: Modifier = Modifier,
    style: ScrollIndicatorStyle = ScrollIndicatorStyle,
) {
    ScrollIndicator(rememberScrollIndicatorState(state), modifier, style)
}

@Composable
fun ScrollIndicator(
    state: ScrollState,
    modifier: Modifier = Modifier,
    style: ScrollIndicatorStyle = ScrollIndicatorStyle,
) {
    ScrollIndicator(rememberScrollIndicatorState(state), modifier, style)
}

@Composable
private fun ScrollIndicator(
    state: ScrollIndicatorState,
    modifier: Modifier = Modifier,
    style: ScrollIndicatorStyle = ScrollIndicatorStyle,
) {
    with(LocalScrollIndicatorOverride.current) {
        ScrollIndicatorOverrideScope(state, modifier, style).ScrollIndicator()
    }
}

internal interface ScrollIndicatorOverride {
    @Composable
    fun ScrollIndicatorOverrideScope.ScrollIndicator()
}

internal class ScrollIndicatorOverrideScope(
    val state: ScrollIndicatorState,
    val modifier: Modifier,
    val style: ScrollIndicatorStyle,
)

// Adapted from AOSP's View.awakenScrollBars: shown at once, faded after a rest, and four rests long when it appears.
internal object DefaultScrollIndicatorOverride : ScrollIndicatorOverride {
    @Composable
    override fun ScrollIndicatorOverrideScope.ScrollIndicator() {
        val awake by produceState(false, state) {
            var rests = INITIAL_RESTS
            snapshotFlow { state.isScrollInProgress }.collectLatest { scrolling ->
                value = true
                if (!scrolling) {
                    val rest = HideDelay * rests
                    rests = 1
                    delay(rest)
                    value = false
                }
            }
        }
        val shown = awake && state.isScrollable
        val alpha by animateFloatAsState(if (shown) 1f else 0f, if (shown) snap() else HideSpec)
        val resolver = rememberStyleResolver(ScrollIndicatorStyle.Default, style, ::ScrollIndicatorStyleScopeImpl)
        ScrollIndicatorBar(
            position = { state.positionFraction },
            size = { state.sizeFraction },
            resolver = resolver,
            modifier = modifier.styleResolver(resolver).graphicsLayer { this.alpha = alpha },
        )
    }
}

// Adapted from Wear Compose Material 3's ScrollIndicator: its track, thumb and gaps, drawn straight along the whole edge.
@Composable
internal fun ScrollIndicatorBar(
    position: () -> Float,
    size: () -> Float,
    resolver: StyleResolver,
    modifier: Modifier = Modifier,
    width: Dp = IndicatorWidth,
    minLength: Dp = MinIndicatorLength,
) {
    Spacer(
        modifier
            .padding(end = EdgePadding)
            .width(width)
            .drawBehind {
                resolver.resolve {
                    drawIndicator(position(), size(), minLength, IndicatorColor.value, TrackColor.value)
                }
            },
    )
}

// Adapted from AOSP's ScrollBarUtils.getThumbLength: as long as the part in view, and no shorter than the minimum.
internal fun Density.indicatorThumbLength(
    trackLength: Float,
    sizeFraction: Float,
    minLength: Dp,
): Float {
    val min = minLength.toPx().coerceAtMost(trackLength)
    return (trackLength * sizeFraction).coerceIn(min, trackLength)
}

private fun DrawScope.drawIndicator(
    position: Float,
    sizeFraction: Float,
    minLength: Dp,
    indicatorColor: Color,
    trackColor: Color,
) {
    val gapHeight = GapHeight.toPx()
    val gap = size.width + gapHeight
    val length = size.height + gapHeight
    val origin = -gapHeight / 2
    val thumb = indicatorThumbLength(size.height, sizeFraction, minLength) + gapHeight
    val start = position.coerceIn(0f, 1f) * (length - thumb)
    drawSegment(origin, start, gap, trackColor)
    drawSegment(origin + start, thumb, gap, indicatorColor)
    drawSegment(origin + start + thumb, length - start - thumb, gap, trackColor)
}

private fun DrawScope.drawSegment(
    start: Float,
    length: Float,
    gap: Float,
    color: Color,
) {
    val width = size.width
    val x = width / 2
    if (length <= gap) {
        if (length <= 0f) return
        val fraction = length / gap
        drawCircle(
            color = color.copy(alpha = color.alpha * fraction),
            radius = lerp(0f, width / 2, fraction),
            center = Offset(x, start + length / 2),
        )
    } else {
        drawLine(color, Offset(x, start + gap / 2), Offset(x, start + length - gap / 2), width, StrokeCap.Round)
    }
}

internal val LocalScrollIndicatorOverride: ProvidableCompositionLocal<ScrollIndicatorOverride> =
    staticCompositionLocalOf { DefaultScrollIndicatorOverride }

private const val INITIAL_RESTS = 4

fun interface ScrollIndicatorStyle : CustomStyle<ScrollIndicatorStyleScope> {
    companion object : ScrollIndicatorStyle {
        override fun ScrollIndicatorStyleScope.applyStyle() {}

        val Default = ScrollIndicatorStyle {
            indicatorColor(theme.colors.onSurfaceVariant)
            trackColor(theme.colors.outlineVariant)
        }
    }
}

interface ScrollIndicatorStyleScope : StyleScope {
    fun indicatorColor(value: Color) = IndicatorColor.provide(value)

    fun trackColor(value: Color) = TrackColor.provide(value)
}

internal class ScrollIndicatorStyleScopeImpl(
    style: StyleScope,
) : StyleScope by style,
    ScrollIndicatorStyleScope

private val IndicatorColor = stylePropertyOf("ScrollIndicator.IndicatorColor", ::lerpColor) { Color.Unspecified }
private val TrackColor = stylePropertyOf("ScrollIndicator.TrackColor", ::lerpColor) { Color.Unspecified }
private val IndicatorWidth = 4.dp
private val MinIndicatorLength = 8.dp
private val GapHeight = 3.dp
private val EdgePadding = 2.dp
private val HideSpec = tween<Float>(250, easing = LinearEasing)
private val HideDelay = 300.milliseconds
