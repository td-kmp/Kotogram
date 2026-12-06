package com.xbot.kotogram.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur

internal enum class ScrollEdge { Top, Bottom }

@Immutable
internal class ScrollEdgeEffectStyle(
    val containerColor: Color,
    val blurRadius: Dp,
    val blurLead: Dp,
    val tintAlpha: Float,
    val hairlineColor: Color,
    val fadeSpec: FiniteAnimationSpec<Float>,
)

internal fun TopBarStyleScope.scrollEdgeEffectStyle(): ScrollEdgeEffectStyle = ScrollEdgeEffectStyle(
    containerColor = containerColor,
    blurRadius = edgeBlurRadius,
    blurLead = edgeBlurLead,
    tintAlpha = edgeTintAlpha,
    hairlineColor = edgeHairlineColor,
    fadeSpec = edgeFadeSpec,
)

// Adapted from UIKit's scroll edge effect under a bar, read in iOS 27.2's layers: its blur, mask, tint and colour matrix; mirrored for a bar at the bottom.
@Composable
internal fun ScrollEdgeEffect(
    haze: HazeState,
    edge: ScrollEdge,
    visible: Boolean,
    inset: Int,
    style: ScrollEdgeEffectStyle,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(style.fadeSpec),
        exit = fadeOut(style.fadeSpec),
        label = "scrollEdgeEffect",
    ) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .drawWithContent {
                    drawContent()
                    val y = if (edge == ScrollEdge.Top) size.height - 1f else 0f
                    drawRect(style.hairlineColor, Offset(0f, y), Size(size.width, 1f))
                },
        ) {
            val falloffStart = (inset - with(LocalDensity.current) { style.blurLead.roundToPx() }).coerceAtLeast(0)
            val height = constraints.maxHeight
            val blur = remember(style, edge, falloffStart, height) {
                HazeBlurStyle {
                    blurEnabled(true)
                    blurRadius(style.blurRadius)
                    noiseFactor(0f)
                    backgroundColor(style.containerColor)
                    progressive(edge.progressive(falloffStart, height))
                }
            }
            // Hack: Haze's progressive mask would fade a tint of its own with the blur, and UIKit's tint is even.
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { colorFilter = EdgeColorFilter }
                    .hazeBlur(HazeInput.Sources(haze), blur)
                    .drawWithContent {
                        drawContent()
                        drawRect(style.containerColor, alpha = style.tintAlpha)
                    },
            )
        }
    }
}

private fun ScrollEdge.progressive(
    falloffStart: Int,
    height: Int,
): HazeProgressive = when (this) {
    ScrollEdge.Top -> HazeProgressive.verticalGradient(
        easing = EdgeBlurFalloff,
        startY = falloffStart.toFloat(),
        startIntensity = 1f,
        endIntensity = EDGE_BLUR_END,
    )

    ScrollEdge.Bottom -> HazeProgressive.verticalGradient(
        easing = MirroredEdgeBlurFalloff,
        startY = 0f,
        startIntensity = EDGE_BLUR_END,
        endY = (height - falloffStart).coerceAtLeast(1).toFloat(),
        endIntensity = 1f,
    )
}

private const val EDGE_BLUR_END = 0.57f

@Suppress("MagicNumber")
private val EdgeColorFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        [
            1.1969f, -0.1789f, -0.0180f, 0f, 7.65f,
            -0.0531f, 1.0712f, -0.0181f, 0f, 7.65f,
            -0.0532f, -0.1787f, 1.2320f, 0f, 7.65f,
            0f, 0f, 0f, 1f, 0f,
        ],
    ),
)

@Suppress("MagicNumber")
private val EdgeBlurMask: FloatArray = [1f, 0.87f, 0.75f, 0.69f, 0.68f, 0.66f, 0.63f, 0.59f, 0.57f, 0.57f, 0.57f]

private val EdgeBlurFalloff = Easing { fraction ->
    val position = fraction.coerceIn(0f, 1f) * EdgeBlurMask.lastIndex
    val index = position.toInt().coerceAtMost(EdgeBlurMask.lastIndex - 1)
    val value = EdgeBlurMask[index] + (EdgeBlurMask[index + 1] - EdgeBlurMask[index]) * (position - index)
    (EdgeBlurMask.first() - value) / (EdgeBlurMask.first() - EdgeBlurMask.last())
}

private val MirroredEdgeBlurFalloff = Easing { fraction -> 1f - EdgeBlurFalloff.transform(1f - fraction) }
