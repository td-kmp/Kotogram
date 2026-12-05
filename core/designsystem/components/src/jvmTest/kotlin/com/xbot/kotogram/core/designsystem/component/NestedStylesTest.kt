@file:OptIn(ExperimentalFoundationStyleApi::class)

package com.xbot.kotogram.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.style.CustomStyle
import androidx.compose.foundation.style.ExperimentalFoundationStyleApi
import androidx.compose.foundation.style.MutableStyleState
import androidx.compose.foundation.style.NestedStyleKey
import androidx.compose.foundation.style.NestedStyleProviderStyleScope
import androidx.compose.foundation.style.Style
import androidx.compose.foundation.style.StyleScope
import androidx.compose.foundation.style.StyleState
import androidx.compose.foundation.style.border
import androidx.compose.foundation.style.contentColor
import androidx.compose.foundation.style.disabled
import androidx.compose.foundation.style.styleAppearance
import androidx.compose.foundation.style.stylePlacement
import androidx.compose.foundation.style.styleResolver
import androidx.compose.foundation.style.toCommonStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.style.rememberNestedStyleResolver
import com.xbot.kotogram.core.designsystem.style.rememberStyleResolvers
import com.xbot.kotogram.core.designsystem.style.styleResolvers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

@OptIn(ExperimentalTestApi::class)
class NestedStylesTest {
    @Test
    fun slotsTakeTheirStylesAndTheComponentKeepsItsOwnThroughAStateChange() =
        runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
            val state = MutableStyleState(null)
            setContent {
                KotogramTheme(darkTheme = false, dynamicColor = false) {
                    val resolvers = rememberStyleResolvers(Plain, Probe, ::ProbeStyleScopeImpl, state)
                    Row(
                        Modifier
                            .testTag(COMPONENT)
                            .styleResolvers(resolvers)
                            .stylePlacement(resolvers.properties)
                            .styleAppearance(resolvers.properties),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Spacer(Modifier.width(INSET.dp))
                        Slot(First, state)
                        Slot(Second, state)
                    }
                }
            }
            assertEquals(
                COMPONENT_HEIGHT,
                onNodeWithTag(COMPONENT).getUnclippedBoundsInRoot().run {
                    bottom - top
                }.value,
            )
            checkComponent()
            assertEquals(Color.Green, pixel(FIRST_X, MIDDLE))
            assertEquals(Color.Blue, pixel(SECOND_X, MIDDLE))
            state.isEnabled = false
            waitForIdle()
            assertEquals(
                COMPONENT_HEIGHT,
                onNodeWithTag(COMPONENT).getUnclippedBoundsInRoot().run {
                    bottom - top
                }.value,
            )
            checkComponent()
            assertEquals(Color.Yellow, pixel(FIRST_X, MIDDLE))
            assertEquals(Color.Blue, pixel(SECOND_X, MIDDLE))
        }

    private fun ComposeUiTest.checkComponent() {
        assertEquals(Color.Black, pixel(0, MIDDLE), "the component's border, set after its nested styles")
        assertEquals(Color.Red, pixel(BACKGROUND_X, MIDDLE), "the component's background")
        assertNotEquals(Color.Black, pixel(SLOT_EDGE_X, MIDDLE), "the component's border leaked into a slot")
    }
}

@Composable
private fun Slot(
    key: NestedStyleKey,
    state: StyleState,
) {
    val resolver = rememberNestedStyleResolver(key, state)
    Box(Modifier.size(SLOT.dp).styleResolver(resolver).styleAppearance(resolver), contentAlignment = Alignment.Center) {
        Icon(ColorPainter(Color.White), contentDescription = null)
    }
}

private interface ProbeStyleScope :
    StyleScope,
    NestedStyleProviderStyleScope {
    fun first(style: Style) = provideNestedStyle(First, style.toCommonStyle())

    fun second(style: Style) = provideNestedStyle(Second, style.toCommonStyle())
}

private class ProbeStyleScopeImpl(
    style: StyleScope,
    nested: NestedStyleProviderStyleScope,
) : StyleScope by style,
    NestedStyleProviderStyleScope by nested,
    ProbeStyleScope

private fun interface ProbeStyle : CustomStyle<ProbeStyleScope>

private val Plain = ProbeStyle { }

private val Probe = ProbeStyle {
    minHeight(COMPONENT_HEIGHT.dp)
    first {
        contentColor(Color.Green)
        disabled { contentColor(Color.Yellow) }
    }
    second { contentColor(Color.Blue) }
    border(2.dp, Color.Black)
    background(Color.Red)
}

@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.pixel(
    x: Int,
    y: Int,
): Color = onRoot().captureToImage().toPixelMap()[x, y]

private val First = NestedStyleKey("First")
private val Second = NestedStyleKey("Second")
private const val WIDTH = 120
private const val HEIGHT = 60
private const val COMPONENT = "component"
private const val COMPONENT_HEIGHT = 40f
private const val SLOT = 30
private const val MIDDLE = 20
private const val FIRST_X = 25
private const val SECOND_X = 55
private const val SLOT_EDGE_X = 11
private const val INSET = 10
private const val BACKGROUND_X = 5
