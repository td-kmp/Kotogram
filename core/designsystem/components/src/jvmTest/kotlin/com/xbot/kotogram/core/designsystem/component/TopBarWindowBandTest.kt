package com.xbot.kotogram.core.designsystem.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.icon.KotogramIcons
import com.xbot.kotogram.core.designsystem.style.ProvideFormFactor
import dev.nucleusframework.window.LocalWindowChromeInsets
import dev.nucleusframework.window.WindowChromeInsets
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class TopBarWindowBandTest {
    @Test
    fun theRowLiesInTheBandAsAppKitsToolbarDoes() = runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
        setContent {
            KotogramTheme(darkTheme = false, dynamicColor = false) {
                ProvideFormFactor(laptop = true) {
                    CompositionLocalProvider(
                        LocalWindowChromeInsets provides WindowChromeInsets(PaddingValues(start = CONTROLS), BAND),
                        LocalTopBarOverride provides AppleTopBarOverride,
                    ) {
                        TopBar(
                            modifier = Modifier.fillMaxWidth().testTag(BAR),
                            title = { Text(TITLE) },
                            actions = {
                                clickableItem(onClick = {}, icon = KotogramIcons.Camera, label = STORY)
                                prominentItem(onClick = {}, icon = KotogramIcons.Compose, label = COMPOSE)
                            },
                            style = TopBarStyle { centeredTitle(false) },
                        ) {
                            SearchField(
                                state = rememberTextFieldState(),
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .fillMaxWidth()
                                    .testTag(FIELD),
                                placeholder = SEARCH,
                            )
                        }
                    }
                }
            }
        }
        waitForIdle()
        System.getenv("TOP_BAR_FRAMES")?.let { out ->
            ImageIO.write(onRoot().captureToImage().toAwtImage(), "png", File(out, "window-band.png"))
        }
        val field = onNodeWithTag(FIELD).getUnclippedBoundsInRoot()
        val title = onNodeWithText(TITLE).getUnclippedBoundsInRoot()
        val story = onNodeWithContentDescription(STORY).getUnclippedBoundsInRoot()
        val compose = onNodeWithContentDescription(COMPOSE).getUnclippedBoundsInRoot()
        assertEquals(8.dp, field.left)
        assertEquals(WIDTH.dp - 16.dp, field.width)
        assertEquals(CONTROLS + 8.dp + 20.dp, title.left)
        assertEquals(36.dp, story.width)
        assertEquals(36.dp, compose.width)
        assertEquals(8.dp, compose.left - story.right)
        assertEquals(8.dp, WIDTH.dp - compose.right)
        assertEquals((BAND - 36.dp) / 2, compose.top)
    }
}

private const val WIDTH = 700
private const val HEIGHT = 160
private val BAND = 52.dp
private val CONTROLS = 80.dp
private const val BAR = "bar"
private const val FIELD = "field"
private const val TITLE = "Chats"
private const val STORY = "New story"
private const val COMPOSE = "New message"
private const val SEARCH = "Search"
