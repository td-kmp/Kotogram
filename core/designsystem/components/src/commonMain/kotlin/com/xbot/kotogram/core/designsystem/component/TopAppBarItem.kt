package com.xbot.kotogram.core.designsystem.component

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector

// Adapted from Calf's UIKitUIBarButtonItem: an item, not a composable, so a native bar can show it and a look can group it.
@Immutable
class TopAppBarItem(
    val label: String,
    val icon: ImageVector? = null,
    val enabled: Boolean = true,
    val prominent: Boolean = false,
    val onClick: () -> Unit,
)
