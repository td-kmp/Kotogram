package com.xbot.kotogram.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import com.xbot.kotogram.core.designsystem.KotogramTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class FastScrollerTest {
    @Test
    fun aDraggedThumbTurnsPrimaryAndShowsTheSectionBubble() = runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
        mainClock.autoAdvance = false
        var primary = Color.Unspecified
        var onPrimary = Color.Unspecified
        setContent {
            KotogramTheme(darkTheme = false, dynamicColor = false) {
                primary = KotogramTheme.colors.primary
                onPrimary = KotogramTheme.colors.onPrimary
                val state = rememberLazyListState()
                Box(Modifier.fillMaxSize().background(KotogramTheme.colors.surface)) {
                    LazyColumn(state = state, modifier = Modifier.fillMaxSize()) {
                        items(ITEMS) { Spacer(Modifier.fillMaxWidth().height(ITEM_HEIGHT.dp)) }
                    }
                    FastScroller(
                        state = state,
                        sections = List(ITEMS / SECTION_SIZE) { FastScrollerSection("${'A' + it}", it * SECTION_SIZE) },
                        modifier = Modifier.align(Alignment.TopEnd).fillMaxHeight().testTag(SCROLLER),
                    )
                }
            }
        }
        mainClock.advanceTimeBy(SETTLE_MILLIS)
        onNodeWithTag(SCROLLER).performTouchInput {
            down(Offset(width - THUMB_INSET, THUMB_GRIP))
            moveBy(Offset(0f, DRAG))
        }
        mainClock.advanceTimeBy(SETTLE_MILLIS)
        val image = onRoot().captureToImage()
        File("build/fast-scroller-drag.png").also { it.parentFile.mkdirs() }
            .let { ImageIO.write(image.toAwtImage(), "png", it) }
        val pixels = image.toPixelMap()
        val thumbRows = (0 until HEIGHT).count { pixels[WIDTH - THUMB_INSET.toInt(), it] == primary }
        assertTrue(thumbRows >= MIN_THUMB_ROWS, "thumb rows in primary: $thumbRows")
        val bubble = (WIDTH - BUBBLE_LEFT until WIDTH - BUBBLE_RIGHT).flatMap { x ->
            (0 until BUBBLE_BOTTOM).map { pixels[x, it] }
        }
        assertTrue(bubble.count { it == primary } >= MIN_BUBBLE_PIXELS, "bubble pixels in primary")
        assertTrue(bubble.any { it == onPrimary }, "no letter in onPrimary")
    }
}

private const val WIDTH = 360
private const val HEIGHT = 640
private const val ITEMS = 100
private const val ITEM_HEIGHT = 40
private const val SECTION_SIZE = 10
private const val SETTLE_MILLIS = 500L
private const val THUMB_INSET = 6f
private const val THUMB_GRIP = 40f
private const val DRAG = 60f
private const val MIN_THUMB_ROWS = 40
private const val BUBBLE_LEFT = 114
private const val BUBBLE_RIGHT = 26
private const val BUBBLE_BOTTOM = 200
private const val MIN_BUBBLE_PIXELS = 3000
private const val SCROLLER = "scroller"
