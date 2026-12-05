package com.xbot.kotogram.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import com.xbot.kotogram.core.designsystem.KotogramTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class CheckboxTransitionTest {
    @Test
    fun recordsTheCheckAndUncheckFrames() = runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
        mainClock.autoAdvance = false
        var checked by mutableStateOf(true)
        setContent {
            KotogramTheme(darkTheme = false, dynamicColor = false) {
                Box(Modifier.fillMaxSize().background(KotogramTheme.colors.surface)) {
                    Row {
                        Checkbox(checked = checked, onCheckedChange = {})
                        Checkbox(checked = !checked, onCheckedChange = {}, enabled = false)
                    }
                }
            }
        }
        mainClock.advanceTimeBy(SETTLE_MILLIS)
        val out = File("build/checkbox-frames").apply { mkdirs() }
        listOf(false, true).forEach { target ->
            checked = target
            FRAMES.forEach { millis ->
                mainClock.advanceTimeBy(STEP_MILLIS)
                ImageIO.write(onRoot().captureToImage().toAwtImage(), "png", File(out, "$target-$millis.png"))
            }
        }
    }
}

private const val WIDTH = 120
private const val HEIGHT = 60
private const val SETTLE_MILLIS = 1000L
private const val STEP_MILLIS = 25L
private val FRAMES = List(16) { (it + 1) * STEP_MILLIS }
