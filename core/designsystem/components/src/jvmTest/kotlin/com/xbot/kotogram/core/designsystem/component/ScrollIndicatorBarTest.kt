@file:OptIn(ExperimentalFoundationStyleApi::class)

package com.xbot.kotogram.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.style.ExperimentalFoundationStyleApi
import androidx.compose.foundation.style.styleResolver
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.style.rememberStyleResolver
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ScrollIndicatorBarTest {
    @Test
    fun theThumbAndTheTrackTakeTheStylesColours() = runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
        var thumb = Color.Unspecified
        var track = Color.Unspecified
        setContent {
            KotogramTheme(darkTheme = false, dynamicColor = false) {
                thumb = MaterialTheme.colorScheme.onSurfaceVariant
                track = MaterialTheme.colorScheme.outlineVariant
                Box(Modifier.testTag(BAR)) {
                    val resolver =
                        rememberStyleResolver(
                            ScrollIndicatorStyle.Default,
                            ScrollIndicatorStyle,
                            ::ScrollIndicatorStyleScopeImpl,
                        )
                    ScrollIndicatorBar(
                        position = { 0f },
                        size = { 0.25f },
                        resolver = resolver,
                        modifier = Modifier.fillMaxHeight().styleResolver(resolver),
                    )
                }
            }
        }
        val image = onNodeWithTag(BAR).captureToImage()
        val pixels = image.toPixelMap()
        assertEquals(INDICATOR_WIDTH + EDGE_PADDING, image.width)
        val x = INDICATOR_WIDTH / 2
        assertEquals(thumb, pixels[x, image.height / 8])
        assertEquals(track, pixels[x, image.height * 3 / 4])
    }
}

private const val WIDTH = 40
private const val HEIGHT = 400
private const val INDICATOR_WIDTH = 4
private const val EDGE_PADDING = 2
private const val BAR = "bar"
