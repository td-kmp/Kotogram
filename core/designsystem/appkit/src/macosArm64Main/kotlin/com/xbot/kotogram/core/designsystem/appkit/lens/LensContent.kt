package com.xbot.kotogram.core.designsystem.appkit.lens

import platform.AppKit.NSColor
import platform.AppKit.NSView

// Adapted from Telegram for macOS's LiquidGlassLensContentSource: a view the lens copies, one colour under the lens and another outside it while lifted.
internal class LensContent(
    val view: NSView,
    val lensedTint: NSColor? = null,
    val unlensedTint: NSColor? = null,
)
