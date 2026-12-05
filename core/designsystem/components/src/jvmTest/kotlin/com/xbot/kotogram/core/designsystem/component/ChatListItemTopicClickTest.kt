package com.xbot.kotogram.core.designsystem.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.AnnotatedString
import com.xbot.kotogram.core.designsystem.KotogramTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ChatListItemTopicClickTest {
    @Test
    fun aTapOnTheHighlightedTopicOpensTheTopicAndNotTheChat() =
        runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
            val clicks = setRow(firstUnread = true)
            onNodeWithContentDescription(TOPIC).assertHasClickAction().performTouchInput { click() }
            assertEquals(Clicks(row = 0, topic = 1), clicks.copy())
            onNodeWithTag(ROW).performTouchInput { click(Offset(width - EDGE, height / 2f)) }
            assertEquals(Clicks(row = 1, topic = 1), clicks.copy())
        }

    @Test
    fun aReadFirstTopicIsNoButton() = runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
        setRow(firstUnread = false)
        onAllNodes(hasContentDescription(TOPIC) and hasClickAction(), useUnmergedTree = true).assertCountEquals(0)
    }

    private fun ComposeUiTest.setRow(firstUnread: Boolean): Clicks {
        val clicks = Clicks()
        setContent {
            KotogramTheme(darkTheme = false, dynamicColor = false) {
                ChatListItem(
                    onClick = { clicks.row++ },
                    avatar = {},
                    title = { Title("Forum") },
                    text = {
                        Message(
                            text = AnnotatedString("The last message of the topic"),
                            topics = [ForumTopic(TOPIC, unread = firstUnread), ForumTopic("Another")],
                            onTopicClick = { clicks.topic++ },
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag(ROW),
                )
            }
        }
        return clicks
    }
}

private data class Clicks(
    var row: Int = 0,
    var topic: Int = 0,
)

private const val WIDTH = 400
private const val HEIGHT = 100
private const val ROW = "row"
private const val TOPIC = "General talk"
private const val EDGE = 4f
