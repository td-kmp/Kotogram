package com.xbot.kotogram.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.extensions.isDark
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.flow.collectLatest

internal enum class ScrollEdge { Top, Bottom }

// Adapted from UIKit's UIScrollView edge effects: the content under one edge of a bar, its pixels, its scroll position, and the effect's look.
@Stable
internal class ScrollEdgeState(
    val edge: ScrollEdge,
    look: ScrollEdgeLook,
) {
    val haze = HazeState()
    val visibility = Animatable(0f)
    var look: ScrollEdgeLook by mutableStateOf(look)
    private var content: ScrollableState? by mutableStateOf(null)

    val isContentUnderEdge: Boolean
        get() = when (edge) {
            ScrollEdge.Top -> content?.canScrollBackward == true
            ScrollEdge.Bottom -> content?.canScrollForward == true
        }

    fun link(content: ScrollableState) {
        this.content = content
    }

    fun unlink(content: ScrollableState) {
        if (this.content === content) this.content = null
    }
}

@Immutable
internal class ScrollEdgeLook(
    val color: Color,
    val tintAlpha: Float,
    val hairlineColor: Color,
    val blurLead: Int,
) {
    val colorFilter: ColorFilter = edgeColorFilter(color)
}

@Composable
internal fun rememberScrollEdgeState(edge: ScrollEdge): ScrollEdgeState {
    val colors = KotogramTheme.colors
    val blurLead = with(LocalDensity.current) { EdgeBlurLead.roundToPx() }
    val look = remember(colors.surface, colors.onSurface, blurLead) {
        ScrollEdgeLook(
            color = colors.surface,
            tintAlpha = if (colors.surface.isDark()) DARK_TINT_ALPHA else LIGHT_TINT_ALPHA,
            hairlineColor = colors.onSurface.copy(alpha = HAIRLINE_ALPHA),
            blurLead = blurLead,
        )
    }
    val state = remember(edge) { ScrollEdgeState(edge, look) }
    SideEffect { state.look = look }
    LaunchedEffect(state) {
        snapshotFlow { state.isContentUnderEdge }.collectLatest { under ->
            state.visibility.animateTo(if (under) 1f else 0f, tween(EDGE_FADE_MILLIS))
        }
    }
    return state
}

internal fun Modifier.scrollEdgeSource(
    state: ScrollEdgeState,
    content: ScrollableState,
): Modifier = this then ScrollEdgeLinkElement(state, content) then Modifier.hazeSource(state.haze)

// Adapted from UIKit's scroll edge effect under a bar, read in iOS 27.2's layers: its blur, mask, tint and colour matrix, mirrored for a bar at the bottom; shown while content lies under the edge.
internal fun Modifier.scrollEdgeEffect(
    state: ScrollEdgeState,
    inset: Int = 0,
): Modifier = hazeBlur(
    input = HazeInput.Sources(state.haze),
    style = HazeBlurStyle {
        val look = state.look
        blurEnabled(true)
        blurRadius(EdgeBlurRadius)
        noiseFactor(0f)
        backgroundColor(look.color)
        colorEffects([HazeColorEffect.colorFilter(look.colorFilter)])
        progressive(state.edge.progressive((inset - look.blurLead).coerceAtLeast(0)))
        alpha(state.visibility.value)
    },
).drawWithContent {
    val look = state.look
    val visibility = state.visibility.value
    // Hack: Haze's progressive mask would fade a tint of its own with the blur, and UIKit's tint is even.
    drawRect(look.color, alpha = look.tintAlpha * visibility)
    drawContent()
    val y = if (state.edge == ScrollEdge.Top) size.height - 1f else 0f
    drawRect(look.hairlineColor, Offset(0f, y), Size(size.width, 1f), alpha = visibility)
}

private class ScrollEdgeLinkElement(
    private val state: ScrollEdgeState,
    private val content: ScrollableState,
) : ModifierNodeElement<ScrollEdgeLinkNode>() {
    override fun create(): ScrollEdgeLinkNode = ScrollEdgeLinkNode({ state }, content)

    override fun update(node: ScrollEdgeLinkNode) {
        node.update({ state }, content)
    }

    override fun equals(other: Any?): Boolean =
        other is ScrollEdgeLinkElement && other.state === state && other.content === content

    override fun hashCode(): Int = 31 * state.hashCode() + content.hashCode()
}

internal class ScrollEdgeLinkNode(
    private var resolve: ScrollEdgeLinkNode.() -> ScrollEdgeState?,
    private var content: ScrollableState,
) : Modifier.Node(),
    CompositionLocalConsumerModifierNode {
    private var state: ScrollEdgeState? = null

    override fun onAttach() {
        state = resolve().also { it?.link(content) }
    }

    override fun onDetach() {
        state?.unlink(content)
        state = null
    }

    fun update(
        resolve: ScrollEdgeLinkNode.() -> ScrollEdgeState?,
        content: ScrollableState,
    ) {
        this.resolve = resolve
        state?.unlink(this.content)
        this.content = content
        if (isAttached) state = resolve().also { it?.link(content) }
    }
}

private fun ScrollEdge.progressive(falloffStart: Int): HazeProgressive = when (this) {
    ScrollEdge.Top -> HazeProgressive.verticalGradient(
        easing = EdgeBlurFalloff,
        startY = falloffStart.toFloat(),
        startIntensity = 1f,
        endIntensity = EDGE_BLUR_END,
    )

    ScrollEdge.Bottom -> HazeProgressive.verticalGradient(
        easing = MirroredEdgeBlurFalloff,
        startIntensity = EDGE_BLUR_END,
        endIntensity = 1f,
    )
}

// Adapted from UIKit's colour matrix under a bar (iOS 27.2) without its flat 7.65 offset: each row sums to one, and the offset keeps the effect's own colour, so as it fades in over the background it doesn't flash.
private fun edgeColorFilter(color: Color): ColorFilter {
    val rgb: FloatArray = [color.red, color.green, color.blue]
    val values = FloatArray(MATRIX_SIZE)
    for (row in 0 until CHANNELS) {
        var linear = 0f
        for (column in 0 until CHANNELS) {
            val weight = EdgeColorMatrix[row * CHANNELS + column]
            values[row * MATRIX_COLUMNS + column] = weight
            linear += weight * rgb[column]
        }
        values[row * MATRIX_COLUMNS + CHANNELS + 1] = (rgb[row] - linear) * CHANNEL_MAX
    }
    values[CHANNELS * MATRIX_COLUMNS + CHANNELS] = 1f
    return ColorFilter.colorMatrix(ColorMatrix(values))
}

@Suppress("MagicNumber")
private val EdgeColorMatrix: FloatArray = [
    1.1969f, -0.1789f, -0.0180f,
    -0.0531f, 1.0712f, -0.0181f,
    -0.0532f, -0.1787f, 1.2320f,
]

@Suppress("MagicNumber")
private val EdgeBlurMask: FloatArray = [1f, 0.87f, 0.75f, 0.69f, 0.68f, 0.66f, 0.63f, 0.59f, 0.57f, 0.57f, 0.57f]

private val EdgeBlurFalloff = Easing { fraction ->
    val position = fraction.coerceIn(0f, 1f) * EdgeBlurMask.lastIndex
    val index = position.toInt().coerceAtMost(EdgeBlurMask.lastIndex - 1)
    val value = EdgeBlurMask[index] + (EdgeBlurMask[index + 1] - EdgeBlurMask[index]) * (position - index)
    (EdgeBlurMask.first() - value) / (EdgeBlurMask.first() - EdgeBlurMask.last())
}

private val MirroredEdgeBlurFalloff = Easing { fraction -> 1f - EdgeBlurFalloff.transform(1f - fraction) }

private val EdgeBlurRadius = 15.dp
private val EdgeBlurLead = 16.dp
private const val DARK_TINT_ALPHA = 0.6f
private const val LIGHT_TINT_ALPHA = 0.5f
private const val HAIRLINE_ALPHA = 0.1f
private const val EDGE_FADE_MILLIS = 200
private const val EDGE_BLUR_END = 0.57f
private const val CHANNELS = 3
private const val MATRIX_COLUMNS = 5
private const val MATRIX_SIZE = 20
private const val CHANNEL_MAX = 255f
