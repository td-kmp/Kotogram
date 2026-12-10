package com.xbot.kotogram.core.designsystem.component

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.TopAppBarDefaults as MaterialTopAppBarDefaults

@Stable
class TopAppBarScrollBehavior internal constructor(
    internal val state: TopAppBarState,
    internal val nestedScrollConnection: NestedScrollConnection,
    internal val edge: ScrollEdgeState,
) {
    val collapsedFraction: Float
        get() = state.collapsedFraction
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberTopAppBarScrollBehavior(): TopAppBarScrollBehavior {
    val state = rememberTopAppBarState(initialHeightOffsetLimit = 0f)
    val behavior = MaterialTopAppBarDefaults.exitUntilCollapsedScrollBehavior(state)
    val edge = rememberScrollEdgeState(ScrollEdge.Top)
    return remember(behavior, edge) { TopAppBarScrollBehavior(behavior.state, behavior.nestedScrollConnection, edge) }
}

// Adapted from Material 3's nestedScroll(scrollBehavior.nestedScrollConnection) and UIKit's setContentScrollView(_:for:): what the bar folds over and blurs, and the list whose start it follows.
fun Modifier.topAppBarScrollSource(
    behavior: TopAppBarScrollBehavior,
    content: ScrollableState,
): Modifier = nestedScroll(behavior.nestedScrollConnection).scrollEdgeSource(behavior.edge, content)
