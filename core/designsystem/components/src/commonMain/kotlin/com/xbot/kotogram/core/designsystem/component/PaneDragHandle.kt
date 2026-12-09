package com.xbot.kotogram.core.designsystem.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.VerticalDragHandle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun PaneDragHandle(
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource? = null,
) {
    VerticalDragHandle(modifier = modifier, interactionSource = interactionSource)
}
