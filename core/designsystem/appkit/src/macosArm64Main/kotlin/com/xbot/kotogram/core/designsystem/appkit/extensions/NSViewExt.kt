package com.xbot.kotogram.core.designsystem.appkit.extensions

import kotlinx.cinterop.objcPtr
import kotlinx.cinterop.toLong
import platform.AppKit.NSAppearance
import platform.AppKit.NSAppearanceNameAqua
import platform.AppKit.NSAppearanceNameDarkAqua
import platform.AppKit.NSView
import platform.AppKit.NSWindowAbove

internal fun NSView.handle(): Long = objcPtr().toLong()

internal var NSView.isDark: Boolean
    get() = appearance?.name == NSAppearanceNameDarkAqua
    set(value) {
        appearance = NSAppearance.appearanceNamed(if (value) NSAppearanceNameDarkAqua else NSAppearanceNameAqua)
    }

// Workaround: Nucleus's pass-through view in the title bar hands a press in the band to Compose, so an overlay's clip view goes above the title bar.
internal fun NSView.raiseOverTitlebar() {
    val clip = superview ?: return
    val frame = clip.superview
    if (frame != null && frame == window?.contentView?.superview && frame.subviews.lastOrNull() != clip) {
        frame.addSubview(clip, positioned = NSWindowAbove, relativeTo = null)
    }
}
