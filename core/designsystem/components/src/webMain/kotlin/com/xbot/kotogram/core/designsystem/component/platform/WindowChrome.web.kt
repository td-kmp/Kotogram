package com.xbot.kotogram.core.designsystem.component.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
internal actual fun windowChrome(): WindowChrome? = null

internal actual fun Modifier.windowDragArea(): Modifier = this
