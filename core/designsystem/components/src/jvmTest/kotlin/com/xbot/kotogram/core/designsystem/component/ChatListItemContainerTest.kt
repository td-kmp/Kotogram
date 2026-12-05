package com.xbot.kotogram.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import com.xbot.kotogram.core.designsystem.KotogramTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ChatListItemContainerTest {
    @Test
    fun theContainerAnimatesAsAnimateColorAsStateDoes() = runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
        mainClock.autoAdvance = false
        var pinned by mutableStateOf(false)
        var selected by mutableStateOf(false)
        setContent {
            KotogramTheme(darkTheme = false, dynamicColor = false) {
                val colors = KotogramTheme.colors
                val target = when {
                    selected -> colors.secondaryContainer
                    pinned -> colors.surfaceContainerHigh
                    else -> colors.surface
                }
                val reference by animateColorAsState(target, tween(PIN_MILLIS, easing = EaseInOut))
                Column {
                    ChatListItem(
                        selected = selected,
                        onClick = {},
                        avatar = {},
                        title = { Text("Title") },
                        text = { Text("Text") },
                        pinned = pinned,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Box(Modifier.fillMaxWidth().height(REFERENCE.dp).background(reference))
                }
            }
        }
        mainClock.advanceTimeBy(SETTLE_MILLIS)
        val worst = listOf({ pinned = true }, { selected = true }, { selected = false }, { pinned = false })
            .maxOf { change ->
                change()
                (0 until FRAMES).maxOf {
                    mainClock.advanceTimeBy(STEP_MILLIS)
                    val pixels = onRoot().captureToImage().toPixelMap()
                    pixels[SAMPLE_X, ROW_Y].distanceTo(pixels[SAMPLE_X, pixels.height - 1])
                }
            }
        assertTrue(worst <= TOLERANCE, "the container differs from animateColorAsState by $worst")
    }
}

private fun Color.distanceTo(other: Color): Float =
    maxOf(abs(red - other.red), abs(green - other.green), abs(blue - other.blue)) * 255

private val EaseInOut = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)
private const val PIN_MILLIS = 300
private const val WIDTH = 400
private const val HEIGHT = 120
private const val REFERENCE = 10
private const val SAMPLE_X = 390
private const val ROW_Y = 2
private const val SETTLE_MILLIS = 1000L
private const val STEP_MILLIS = 16L
private const val FRAMES = 25
private const val TOLERANCE = 1f
