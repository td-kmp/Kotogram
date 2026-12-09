package com.xbot.kotogram.core.navigation

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.PaneExpansionState
import androidx.compose.material3.adaptive.layout.PaneScaffoldDirective
import androidx.compose.material3.adaptive.layout.ThreePaneScaffoldScope
import androidx.compose.material3.adaptive.layout.rememberPaneExpansionState
import androidx.compose.material3.adaptive.navigation.BackNavigationBehavior
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation3.scene.SceneStrategy
import com.xbot.kotogram.core.designsystem.component.PaneDragHandle
import kotlin.math.roundToInt

// Adapted from nav3-recipes' Material list-detail: the list and its detail side by side from 660 of width, the list as wide as the user drags it within Telegram Desktop's columnMinimalWidthLeft and columnMaximalWidthLeft.
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
internal fun rememberListDetailPanes(width: Dp): SceneStrategy<NavKey> {
    val limits = remember { ListPaneLimits() }
    val density = LocalDensity.current
    val min = with(density) { ListPaneMinWidth.roundToPx() }
    val max = with(density) { minOf(ListPaneMaxWidth, width - DetailPaneMinWidth).roundToPx() }.coerceAtLeast(min)
    SideEffect {
        limits.min = min
        limits.max = max
    }
    val expansion = rememberPaneExpansionState(consumeDragDelta = limits::consume)
    LaunchedEffect(expansion, max) {
        if (limits.handleCenter > max) expansion.setFirstPaneWidth(max)
    }
    val twoPanes = width >= TwoPaneWidth
    val directive = remember(twoPanes) {
        // Hack: no focus moves to the shown pane, or opening the search from the sidebar's field takes the field's focus.
        PaneScaffoldDirective(
            maxHorizontalPartitions = if (twoPanes) 2 else 1,
            horizontalPartitionSpacerSize = 0.dp,
            maxVerticalPartitions = 1,
            verticalPartitionSpacerSize = 0.dp,
            defaultPanePreferredWidth = ListPaneWidth,
            defaultPanePreferredHeight = PaneScaffoldDirective.Default.defaultPanePreferredHeight,
            excludedBounds = [],
            shouldAutoFocusCurrentDestination = false,
        )
    }
    val dragHandle = remember(limits) { listPaneDragHandle(limits) }
    return rememberListDetailSceneStrategy(
        backNavigationBehavior = BackNavigationBehavior.PopLatest,
        directive = directive,
        paneExpansionDragHandle = dragHandle,
        paneExpansionState = expansion,
    )
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
private fun listPaneDragHandle(
    limits: ListPaneLimits,
): @Composable ThreePaneScaffoldScope.(PaneExpansionState) -> Unit = { state ->
    val interactionSource = remember { MutableInteractionSource() }
    PaneDragHandle(
        modifier = Modifier
            .paneExpansionDraggable(state, LocalMinimumInteractiveComponentSize.current, interactionSource)
            .onPlaced { limits.handleCenter = it.positionInParent().x.roundToInt() + it.size.width / 2 },
        interactionSource = interactionSource,
    )
}

// Hack: Material's pane expansion has no limits, so a drag's delta stops where the list would pass them.
private class ListPaneLimits {
    var min = 0
    var max = 0
    var handleCenter = UNPLACED

    fun consume(delta: Float): Float {
        if (handleCenter == UNPLACED) return delta
        val target = (handleCenter + delta).coerceIn(min.toFloat(), max.toFloat())
        val allowed = target - handleCenter
        handleCenter = target.toInt()
        return allowed
    }
}

private val ListPaneWidth = 300.dp
private val ListPaneMinWidth = 260.dp
private val ListPaneMaxWidth = 540.dp
private val TwoPaneWidth = 660.dp
private val DetailPaneMinWidth = TwoPaneWidth - ListPaneWidth
private const val UNPLACED = -1
