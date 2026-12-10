package com.xbot.kotogram.feature.chats.impl.screen.list

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.telegram.messages.ArchiveSummary
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ChatListStartTest {
    @Test
    fun theArchiveArrivingAfterTheRowsKeepsTheListAtItsStart() = run(scrolledTo = 0) { list ->
        assertEquals(0, list.firstVisibleItemIndex)
        assertEquals(0, list.firstVisibleItemScrollOffset)
    }

    @Test
    fun aListScrolledAwayKeepsItsRowsWhenTheArchiveArrives() = run(scrolledTo = SCROLLED) { list ->
        assertEquals(SCROLLED + 1, list.firstVisibleItemIndex)
    }

    // Adapted from the app's cold start as logged on 2026-12-10: an empty list, then the rows, then the archive's row above them.
    private fun run(
        scrolledTo: Int,
        check: (LazyListState) -> Unit,
    ) = runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
        var rows by mutableStateOf(emptyList<ChatListRow>())
        var archive by mutableStateOf<ArchiveSummary?>(null)
        lateinit var list: LazyListState
        setContent {
            KotogramTheme(darkTheme = true, dynamicColor = false) {
                list = rememberLazyListState()
                ChatListPageContent(
                    state = ChatListPageState(rows = rows),
                    archive = archive,
                    contentPadding = PaddingValues(),
                    onLoadMore = {},
                    onArchiveClick = {},
                    onChatClick = {},
                    listState = list,
                )
            }
        }
        waitForIdle()
        rows = ManyRows
        waitForIdle()
        if (scrolledTo > 0) {
            runOnIdle { list.requestScrollToItem(scrolledTo) }
            waitForIdle()
        }
        archive = ArchiveSummary(chats = emptyList(), unreadChatCount = null, unreadMessageCount = null)
        waitForIdle()
        check(list)
    }
}

private val ManyRows: List<ChatListRow> = (1..ROWS).map { id ->
    sampleRow(id.toLong(), "Chat $id", "Message $id", date = minutesAgo(id), color = id % COLORS)
}

private const val ROWS = 60
private const val SCROLLED = 20
private const val COLORS = 7
private const val WIDTH = 420
private const val HEIGHT = 912
