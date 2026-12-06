@file:OptIn(ExperimentalFoundationStyleApi::class)

package com.xbot.kotogram.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.style.CommonStyle
import androidx.compose.foundation.style.CommonStyleScope
import androidx.compose.foundation.style.ExperimentalFoundationStyleApi
import androidx.compose.foundation.style.MutableStyleState
import androidx.compose.foundation.style.NestedStyleKey
import androidx.compose.foundation.style.Style
import androidx.compose.foundation.style.StyleResolver
import androidx.compose.foundation.style.contentColor
import androidx.compose.foundation.style.disabled
import androidx.compose.foundation.style.styleResolver
import androidx.compose.foundation.style.styleable
import androidx.compose.foundation.style.toCommonStyle
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ContentColorTest {
    @Test
    fun anIconTakesTheNearestStyledAncestorsColour() = runDesktopComposeUiTest(width = SIZE, height = SIZE) {
        setContent {
            OutsideColour {
                val parent =
                    remember {
                        StyleResolver(Style { contentColor(Color.Red) }.toCommonStyle(), MutableStyleState(null))
                    }
                Box(Modifier.styleable(parent)) { Swatch() }
            }
        }
        assertEquals(Color.Red, centre())
    }

    @Test
    fun withoutAStyledAncestorAnIconTakesLocalContentColor() = runDesktopComposeUiTest(width = SIZE, height = SIZE) {
        setContent { OutsideColour { Swatch() } }
        assertEquals(Color.Blue, centre())
    }

    @Test
    fun anExplicitTintWins() = runDesktopComposeUiTest(width = SIZE, height = SIZE) {
        setContent {
            OutsideColour {
                val parent =
                    remember {
                        StyleResolver(Style { contentColor(Color.Red) }.toCommonStyle(), MutableStyleState(null))
                    }
                Box(Modifier.styleable(parent)) { Swatch(tint = Color.Green) }
            }
        }
        assertEquals(Color.Green, centre())
    }

    @Test
    fun aSlotTakesItsNestedStyleInTheComponentsState() = runDesktopComposeUiTest(width = SIZE, height = SIZE) {
        val state = MutableStyleState(null)
        setContent {
            OutsideColour {
                val component = remember {
                    StyleResolver(
                        Style {
                            (this as CommonStyleScope).provideNestedStyle(
                                Slot,
                                Style {
                                    contentColor(Color.Red)
                                    disabled { contentColor(Color.Yellow) }
                                }.toCommonStyle(),
                            )
                        }.toCommonStyle(),
                        state,
                    )
                }
                Box(Modifier.styleable(component)) {
                    val slot = remember { StyleResolver(CommonStyle { applyNestedStyle(Slot) }, state) }
                    Box(Modifier.styleResolver(slot)) { Swatch() }
                }
            }
        }
        assertEquals(Color.Red, centre())
        state.isEnabled = false
        waitForIdle()
        assertEquals(Color.Yellow, centre())
    }
}

@Composable
private fun OutsideColour(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalContentColor provides Color.Blue, content = content)
}

@Composable
private fun Swatch(tint: Color = Color.Unspecified) {
    Icon(ColorPainter(Color.White), contentDescription = null, tint = tint)
}

@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.centre(): Color = onRoot().captureToImage().toPixelMap()[SIZE / 2, SIZE / 2]

private val Slot = NestedStyleKey("Slot")
private const val SIZE = 24
