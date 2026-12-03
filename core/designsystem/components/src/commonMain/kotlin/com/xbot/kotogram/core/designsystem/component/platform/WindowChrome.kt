package com.xbot.kotogram.core.designsystem.component.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier

@Immutable
internal data class WindowChrome(
    val height: Int,
    val start: Int,
    val end: Int,
)

@Composable
internal expect fun windowChrome(): WindowChrome?

internal expect fun Modifier.windowDragArea(): Modifier
