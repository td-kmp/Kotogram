package com.xbot.kotogram.core.designsystem.appkit

import com.xbot.kotogram.core.designsystem.appkit.extensions.raiseOverTitlebar
import kotlinx.cinterop.ExperimentalForeignApi
import platform.AppKit.NSButton
import platform.Foundation.NSMakeRect

@OptIn(ExperimentalForeignApi::class)
internal class OverlayButton : NSButton(frame = NSMakeRect(0.0, 0.0, 0.0, 0.0)) {
    override fun viewDidMoveToWindow() {
        super.viewDidMoveToWindow()
        raiseOverTitlebar()
    }
}
