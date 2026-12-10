package com.xbot.kotogram.core.designsystem.icon

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs
import kotlin.math.ceil

@Composable
fun rememberIconPainter(icon: ImageVector): Painter {
    val density = LocalDensity.current
    return remember(icon, density) { IconPainter(icon, density) }
}

// Adapted from Material Symbols' weight axis: drawn at any size, the icon's lines keep the width they have at its own size.
internal class IconPainter(
    private val icon: ImageVector,
    density: Density,
) : Painter() {
    private val root = IconGroup(icon.root)
    private var alpha = 1f
    private var colorFilter: ColorFilter? = null
    private var cache: ImageBitmap? = null

    override val intrinsicSize: Size = with(density) { Size(icon.defaultWidth.toPx(), icon.defaultHeight.toPx()) }

    override fun applyAlpha(alpha: Float): Boolean {
        this.alpha = alpha
        return true
    }

    override fun applyColorFilter(colorFilter: ColorFilter?): Boolean {
        this.colorFilter = colorFilter
        return true
    }

    override fun DrawScope.onDraw() {
        val pixels = IntSize(ceil(size.width).toInt(), ceil(size.height).toInt())
        if (pixels.width <= 0 || pixels.height <= 0) return
        val image = cache?.takeIf { it.width == pixels.width && it.height == pixels.height }
            ?: ImageBitmap(pixels.width, pixels.height).also { bitmap ->
                val canvasSize = Size(pixels.width.toFloat(), pixels.height.toFloat())
                CanvasDrawScope().draw(this, layoutDirection, Canvas(bitmap), canvasSize) { drawIcon(canvasSize) }
                cache = bitmap
            }
        drawImage(image, dstSize = pixels, alpha = alpha, colorFilter = colorFilter)
    }

    private fun DrawScope.drawIcon(canvasSize: Size) {
        val zoom = canvasSize.width / intrinsicSize.width
        scale(canvasSize.width / icon.viewportWidth, canvasSize.height / icon.viewportHeight, pivot = Offset.Zero) {
            draw(root, zoom)
        }
    }

    private fun DrawScope.draw(
        group: IconGroup,
        zoom: Float,
    ) {
        withTransform({
            transform(group.matrix)
            group.clip?.let { clipPath(it) }
        }) {
            group.children.forEach { child ->
                when (child) {
                    is IconGroup -> draw(child, zoom)
                    is IconShape -> draw(child, zoom)
                }
            }
        }
    }

    private fun DrawScope.draw(
        shape: IconShape,
        zoom: Float,
    ) {
        val source = shape.source
        source.fill?.let { brush ->
            drawPath(shape.path, brush, source.fillAlpha)
            // Workaround: a line drawn as an outline (Telegram's PDFs) thickens or thins by the width it lost or gained.
            if (source.name == LINE_OUTLINE && zoom != 1f) {
                val width = LINE * abs(1f - zoom) / zoom
                if (zoom < 1f) {
                    drawPath(shape.path, brush, source.fillAlpha, Stroke(width, join = StrokeJoin.Round))
                } else {
                    drawPath(
                        shape.path,
                        Color.Black,
                        style = Stroke(width, join = StrokeJoin.Round),
                        blendMode = BlendMode.DstOut,
                    )
                }
            }
        }
        source.stroke?.let { brush ->
            val stroke = Stroke(
                width = source.strokeLineWidth / zoom,
                miter = source.strokeLineMiter,
                cap = source.strokeLineCap,
                join = source.strokeLineJoin,
            )
            drawPath(shape.path, brush, source.strokeAlpha, stroke)
        }
    }
}

private sealed interface IconNode

private class IconGroup(
    group: VectorGroup,
) : IconNode {
    // Adapted from Compose's GroupComponent: the group's matrix, then its clip.
    val matrix = Matrix().apply {
        translate(group.translationX + group.pivotX, group.translationY + group.pivotY)
        rotateZ(group.rotation)
        scale(group.scaleX, group.scaleY)
        translate(-group.pivotX, -group.pivotY)
    }
    val clip: Path? = group.clipPathData.takeIf { it.isNotEmpty() }?.toPath()
    val children: List<IconNode> = group.map { node ->
        when (node) {
            is VectorGroup -> IconGroup(node)
            is VectorPath -> IconShape(node)
        }
    }
}

private class IconShape(
    val source: VectorPath,
) : IconNode {
    val path: Path = source.pathData.toPath().apply { fillType = source.pathFillType }
}

internal const val LINE_OUTLINE = "line"
