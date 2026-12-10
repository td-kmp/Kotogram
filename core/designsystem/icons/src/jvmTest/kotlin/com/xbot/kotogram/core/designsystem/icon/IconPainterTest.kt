package com.xbot.kotogram.core.designsystem.icon

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.paint
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.xbot.kotogram.core.designsystem.extensions.lineFill
import com.xbot.kotogram.core.designsystem.extensions.stroke
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class IconPainterTest {
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun atItsOwnSizeTheIconIsWhatComposeDraws() = runDesktopComposeUiTest(width = 72 * 2, height = 72 * ICONS.size) {
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(3f)) {
                Layout(
                    content = {
                        ICONS.forEach { (name, icon) ->
                            Cell(rememberVectorPainter(icon), "$name-compose")
                            Cell(rememberIconPainter(icon), "$name-ours")
                        }
                    },
                ) { measurables, constraints ->
                    val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        placeables.forEachIndexed { index, placeable ->
                            placeable.place(
                                (index % 2) * 72,
                                (index / 2) * 72,
                            )
                        }
                    }
                }
            }
        }
        waitForIdle()
        ICONS.forEach { (name, _) ->
            val compose = onNodeWithTag("$name-compose").captureToImage().toPixelMap()
            val ours = onNodeWithTag("$name-ours").captureToImage().toPixelMap()
            var worst = 0f
            for (y in 0 until compose.height) {
                for (x in 0 until compose.width) {
                    worst = maxOf(worst, abs(compose[x, y].alpha - ours[x, y].alpha))
                }
            }
            assertTrue(worst <= TOLERANCE, "$name differs by $worst")
        }
    }

    // Workaround: Compose for the desktop registers its graphics only inside a UI test.
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun aStrokeKeepsItsWidthAtHalfAndDoubleSize() = runDesktopComposeUiTest {
        assertEquals(LINE * DENSITY, coverageDownTheMiddle(StrokeLine, side = 120), absoluteTolerance = WIDTH_TOLERANCE)
        assertEquals(LINE * DENSITY, coverageDownTheMiddle(StrokeLine, side = 480), absoluteTolerance = WIDTH_TOLERANCE)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun aLineDrawnAsAnOutlineKeepsItsWidthAtHalfAndDoubleSize() = runDesktopComposeUiTest {
        assertEquals(
            LINE * DENSITY,
            coverageDownTheMiddle(OutlineLine, side = 120),
            absoluteTolerance = WIDTH_TOLERANCE,
        )
        assertEquals(
            LINE * DENSITY,
            coverageDownTheMiddle(OutlineLine, side = 480),
            absoluteTolerance = WIDTH_TOLERANCE,
        )
    }

    private fun coverageDownTheMiddle(
        icon: ImageVector,
        side: Int,
    ): Float {
        val painter = IconPainter(icon, Density(DENSITY))
        val bitmap = ImageBitmap(side, side)
        val size = Size(side.toFloat(), side.toFloat())
        CanvasDrawScope().draw(Density(DENSITY), LayoutDirection.Ltr, Canvas(bitmap), size) {
            with(painter) { draw(size) }
        }
        val pixels = bitmap.toPixelMap()
        return (0 until side).sumOf { y -> pixels[side / 2, y].alpha.toDouble() }.toFloat()
    }
}

@Composable
private fun Cell(
    painter: Painter,
    tag: String,
) {
    Layout(Modifier.testTag(tag).paint(painter)) { _, _ ->
        val side = 24.dp.roundToPx()
        layout(side, side) {}
    }
}

private val ICONS = listOf(
    "compose" to KotogramIcons.Compose,
    "newstory" to KotogramIcons.NewStory,
    "search" to KotogramIcons.Search,
    "loupe" to KotogramIcons.Loupe,
    "editFilled" to KotogramIcons.EditFilled,
    "edit" to KotogramIcons.Edit,
    "pin" to KotogramIcons.Pin,
    "bellOff" to KotogramIcons.BellOff,
    "eyeOff" to KotogramIcons.EyeOff,
)

private val StrokeLine = icon("StrokeLine") {
    stroke(width = LINE) {
        moveTo(2f, 12f)
        lineTo(22f, 12f)
    }
}

private val OutlineLine = icon("OutlineLine") {
    lineFill {
        moveTo(2f, 12f - LINE / 2)
        lineTo(22f, 12f - LINE / 2)
        lineTo(22f, 12f + LINE / 2)
        lineTo(2f, 12f + LINE / 2)
        close()
    }
}

private const val TOLERANCE = 2f / 255f
private const val DENSITY = 10f
private const val WIDTH_TOLERANCE = 0.5f
