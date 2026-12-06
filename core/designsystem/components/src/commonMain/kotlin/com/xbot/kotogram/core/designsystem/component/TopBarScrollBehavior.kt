package com.xbot.kotogram.core.designsystem.component

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

@Stable
class TopBarScrollBehavior internal constructor(
    internal val state: TopAppBarState,
    internal val nestedScrollConnection: NestedScrollConnection,
    internal val haze: HazeState,
    private val content: ScrollableState?,
) {
    val collapsedFraction: Float
        get() = state.collapsedFraction

    // Adapted from Material 3's pinnedScrollBehavior(scrollableState): the scroll indicator's offset tells whether the content is at its start.
    internal val isContentUnderBar: Boolean
        get() = content?.scrollIndicatorState?.let { it.scrollOffset > 0 } ?: (state.contentOffset < 0f)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberTopBarScrollBehavior(content: ScrollableState? = null): TopBarScrollBehavior {
    val state = rememberTopAppBarState(initialHeightOffsetLimit = 0f)
    val behavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(state)
    val haze = rememberHazeState()
    return remember(behavior, haze, content) {
        TopBarScrollBehavior(behavior.state, behavior.nestedScrollConnection, haze, content)
    }
}

fun Modifier.topBarScrollSource(behavior: TopBarScrollBehavior): Modifier =
    nestedScroll(behavior.nestedScrollConnection).hazeSource(behavior.haze)
