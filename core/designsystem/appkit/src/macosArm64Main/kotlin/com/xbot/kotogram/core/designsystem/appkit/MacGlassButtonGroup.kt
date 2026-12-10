package com.xbot.kotogram.core.designsystem.appkit

import com.xbot.kotogram.core.designsystem.appkit.extensions.handle
import com.xbot.kotogram.core.designsystem.appkit.extensions.isDark
import com.xbot.kotogram.core.designsystem.appkit.extensions.raiseOverTitlebar
import com.xbot.kotogram.core.designsystem.appkit.extensions.toArgb
import com.xbot.kotogram.core.designsystem.appkit.extensions.toNSColor
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import platform.AppKit.NSButton
import platform.AppKit.NSColor
import platform.AppKit.NSFocusRingTypeNone
import platform.AppKit.NSGlassEffectView
import platform.AppKit.NSImage
import platform.AppKit.NSImageOnly
import platform.AppKit.NSView
import platform.AppKit.NSViewHeightSizable
import platform.AppKit.NSViewWidthSizable
import platform.Foundation.NSClassFromString
import platform.Foundation.NSData
import platform.Foundation.NSMakeRect
import platform.Foundation.NSMakeSize
import platform.Foundation.dataWithBytes

// Adapted from AppKit's toolbar item groups on macOS 26: borderless items in one glass capsule.
@OptIn(ExperimentalForeignApi::class)
class MacGlassButtonGroup {
    private val clickEvents = MutableSharedFlow<Int>(extraBufferCapacity = EVENT_BUFFER)
    private val buttons = mutableListOf<NSButton>()
    private val targets = mutableListOf<ActionTarget>()
    private val glass = NSGlassEffectView().apply {
        autoresizingMask = NSViewWidthSizable or NSViewHeightSizable
    }
    private val root = GroupView(this).apply { addSubview(glass) }
    private var tint: NSColor = NSColor.labelColor

    val viewHandle: Long get() = root.handle()

    var isDark: Boolean
        get() = root.isDark
        set(value) {
            root.isDark = value
        }

    var tintColor: Int
        get() = tint.toArgb()
        set(value) {
            tint = value.toNSColor()
            buttons.forEach { it.contentTintColor = tint }
        }

    fun clicks(): Flow<Int> = clickEvents

    fun setItemCount(count: Int) {
        while (buttons.size < count) {
            val index = buttons.size
            val target = ActionTarget { clickEvents.tryEmit(index) }
            targets += target
            buttons += NSButton(frame = NSMakeRect(0.0, 0.0, 0.0, 0.0)).apply {
                title = ""
                this.target = target
                action = ActionSelector
                bordered = false
                imagePosition = NSImageOnly
                refusesFirstResponder = true
                focusRingType = NSFocusRingTypeNone
                contentTintColor = tint
            }.also(root::addSubview)
        }
        while (buttons.size > count) {
            buttons.removeLast().removeFromSuperview()
            targets.removeLast()
        }
        root.needsLayout = true
    }

    // Workaround: the PNG is at the screen's scale, and only the image's size in points makes AppKit draw it sharp.
    fun setItem(
        index: Int,
        png: ByteArray,
        points: Double,
        label: String,
        enabled: Boolean,
    ) {
        val button = buttons.getOrNull(index) ?: return
        if (png.isNotEmpty()) {
            val data = png.usePinned { NSData.dataWithBytes(it.addressOf(0), png.size.toULong()) }
            button.image = NSImage(data = data).apply {
                size = NSMakeSize(points, points)
                template = true
            }
        }
        button.toolTip = label
        button.setAccessibilityLabel(label)
        button.enabled = enabled
    }

    internal fun layoutContent() {
        root.bounds.useContents {
            glass.cornerRadius = size.height / 2
            glass.setFrame(NSMakeRect(0.0, 0.0, size.width, size.height))
            val slot = size.width / buttons.size.coerceAtLeast(1)
            buttons.forEachIndexed { index, button ->
                button.setFrame(NSMakeRect(slot * index, 0.0, slot, size.height))
            }
        }
    }

    companion object {
        val isSupported: Boolean
            get() = NSClassFromString("NSGlassEffectView") != null
    }
}

@OptIn(ExperimentalForeignApi::class)
private class GroupView(
    private val group: MacGlassButtonGroup,
) : NSView(frame = NSMakeRect(0.0, 0.0, 0.0, 0.0)) {
    override fun isFlipped(): Boolean = true

    override fun layout() {
        super.layout()
        group.layoutContent()
    }

    override fun viewDidMoveToWindow() {
        super.viewDidMoveToWindow()
        raiseOverTitlebar()
    }
}

private const val EVENT_BUFFER = 16
