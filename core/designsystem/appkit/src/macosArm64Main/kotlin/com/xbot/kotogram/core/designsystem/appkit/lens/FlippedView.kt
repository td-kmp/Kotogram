package com.xbot.kotogram.core.designsystem.appkit.lens

import kotlinx.cinterop.ExperimentalForeignApi
import platform.AppKit.NSView
import platform.Foundation.NSMakeRect

@OptIn(ExperimentalForeignApi::class)
internal class FlippedView : NSView(frame = NSMakeRect(0.0, 0.0, 0.0, 0.0)) {
    override fun isFlipped(): Boolean = true
}
