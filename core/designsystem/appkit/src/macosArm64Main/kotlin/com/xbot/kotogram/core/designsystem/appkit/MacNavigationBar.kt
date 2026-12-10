package com.xbot.kotogram.core.designsystem.appkit

import com.xbot.kotogram.core.designsystem.appkit.extensions.handle
import com.xbot.kotogram.core.designsystem.appkit.extensions.isDark
import com.xbot.kotogram.core.designsystem.appkit.extensions.toNSColor
import com.xbot.kotogram.core.designsystem.appkit.lens.FlippedView
import com.xbot.kotogram.core.designsystem.appkit.lens.GlassSelectionLens
import com.xbot.kotogram.core.designsystem.appkit.lens.LensAnimation
import com.xbot.kotogram.core.designsystem.appkit.lens.LensContent
import kotlinx.cinterop.CValue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import platform.AppKit.NSAnimationContext
import platform.AppKit.NSColor
import platform.AppKit.NSEvent
import platform.AppKit.NSEventMaskLeftMouseDragged
import platform.AppKit.NSEventMaskLeftMouseUp
import platform.AppKit.NSEventTypeLeftMouseUp
import platform.AppKit.NSFont
import platform.AppKit.NSFontWeightBold
import platform.AppKit.NSGlassEffectView
import platform.AppKit.NSImage
import platform.AppKit.NSImageView
import platform.AppKit.NSTextAlignmentCenter
import platform.AppKit.NSTextField
import platform.AppKit.NSView
import platform.AppKit.NSViewHeightSizable
import platform.AppKit.NSViewWidthSizable
import platform.AppKit.labelWithString
import platform.CoreGraphics.CGRect
import platform.Foundation.NSClassFromString
import platform.Foundation.NSData
import platform.Foundation.NSMakeRect
import platform.Foundation.NSMakeSize
import platform.Foundation.NSPoint
import platform.Foundation.dataWithBytes
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

// Adapted from Telegram for macOS's main.tabbar.loom, GlassSegmentView and Loom's TabGroup: equal slots in a glass capsule 48 high, the unread count from a slot's middle, the selection a glass lens that lifts while pressed and follows the pointer, the icons in the accent under it.
@Suppress("TooManyFunctions")
@OptIn(ExperimentalForeignApi::class)
class MacNavigationBar {
    private val selections = MutableSharedFlow<Int>(extraBufferCapacity = EVENT_BUFFER)
    private val icons = mutableListOf<NSImageView>()
    private val badges = mutableListOf<NSTextField>()
    private val pill = FlippedView().apply {
        wantsLayer = true
        layer?.cornerRadius = ITEM_HEIGHT / 2
    }
    private val content: BarContentView = BarContentView(this).apply {
        addSubview(pill)
        fillsAndOverflows()
    }
    private val lens = GlassSelectionLens(content)
    private val glass = NSGlassEffectView().apply {
        cornerRadius = HEIGHT / 2
        autoresizingMask = NSViewWidthSizable or NSViewHeightSizable
    }
    private val root = FlippedView().apply {
        fillsAndOverflows()
        addSubview(glass)
        addSubview(content)
    }
    private var selected = -1
    private var position: Double? = null
    private var lifted = false
    private var accentColor: NSColor = NSColor.controlAccentColor
    private var textColor: NSColor = NSColor.labelColor
    private var pillColor: NSColor = NSColor.clearColor

    val viewHandle: Long get() = root.handle()

    var isDark: Boolean
        get() = root.isDark
        set(value) {
            root.isDark = value
        }

    var selectedIndex: Int
        get() = selected
        set(value) {
            if (selected == value) return
            val animated = selected >= 0
            selected = value
            if (lifted) return
            position = value.toDouble()
            tintIcons()
            layoutContent(if (animated) LensAnimation.Spring(SELECTION_DURATION) else LensAnimation.Immediate)
        }

    fun selections(): Flow<Int> = selections

    fun setColors(
        accent: Int,
        text: Int,
        tint: Int,
        selection: Int,
    ) {
        accentColor = accent.toNSColor()
        textColor = text.toNSColor()
        pillColor = selection.toNSColor()
        glass.tintColor = tint.toNSColor()
        pill.layer?.backgroundColor = pillColor.CGColor
        tintIcons()
    }

    fun setItemCount(count: Int) {
        if (icons.size == count) return
        while (icons.size < count) {
            icons += NSImageView().also { (lens.lensView?.contentView ?: content).addSubview(it) }
            badges += badge().also(content::addSubview)
        }
        while (icons.size > count) {
            icons.removeLast().removeFromSuperview()
            badges.removeLast().removeFromSuperview()
        }
        tintIcons()
        content.needsLayout = true
    }

    // Workaround: the PNG is at the screen's scale, and only the image's size in points makes AppKit draw it sharp.
    fun setItem(
        index: Int,
        png: ByteArray,
        points: Double,
        label: String,
        badge: String,
        badgeColor: Int,
    ) {
        val icon = icons.getOrNull(index) ?: return
        if (png.isNotEmpty()) {
            val data = png.usePinned { NSData.dataWithBytes(it.addressOf(0), png.size.toULong()) }
            icon.image = NSImage(data = data).apply {
                size = NSMakeSize(points, points)
                template = true
            }
        }
        icon.toolTip = label
        icon.setAccessibilityLabel(label)
        val view = badges[index]
        view.stringValue = badge
        view.hidden = badge.isEmpty()
        view.layer?.backgroundColor = badgeColor.toNSColor().CGColor
        content.needsLayout = true
    }

    @Suppress("LoopWithTooManyJumpStatements")
    internal fun press(event: NSEvent) {
        val window = content.window ?: return
        val startX = content.convertPoint(event.locationInWindow, fromView = null).useContents { x }
        val pressed = nearestSlot(startX) ?: return
        var current = pressed.toDouble()
        var moved = false
        lens.updateMode(icons)
        lifted = lens.liftsOnPress
        if (pressed != selected || lifted) move(current, animated = true)
        while (true) {
            val next = window.nextEventMatchingMask(NSEventMaskLeftMouseDragged or NSEventMaskLeftMouseUp) ?: break
            if (next.type == NSEventTypeLeftMouseUp) {
                val index = current.roundToInt()
                lifted = false
                move(index.toDouble(), animated = true)
                if (!moved || index != selected) selections.tryEmit(index)
                break
            }
            val x = content.convertPoint(next.locationInWindow, fromView = null).useContents { x }
            moved = moved || abs(x - startX) > DRAG_SLOP
            if (moved) {
                current = positionForCenter(slotMid(pressed) + x - startX)
                move(current, animated = false)
            }
        }
    }

    internal fun layoutContent(animation: LensAnimation = LensAnimation.Immediate) {
        if (lens.updateMode(icons)) {
            lifted = false
            badges.forEach { content.addSubview(it) }
        }
        icons.forEachIndexed { index, icon ->
            val left = slotLeft(index)
            val width = slotLeft(index + 1) - left
            val side = icon.image?.size?.useContents { width } ?: 0.0
            icon.setFrame(
                NSMakeRect(left + floor((width - side) / 2), INSET + floor((ITEM_HEIGHT - side) / 2), side, side),
            )
            val badge = badges[index]
            badge.sizeToFit()
            val badgeWidth = maxOf(BADGE_HEIGHT, badge.frame.useContents { size.width } + 2 * BADGE_PADDING)
            badge.setFrame(NSMakeRect(left + width / 2, BADGE_TOP, badgeWidth, BADGE_HEIGHT))
        }
        val frame = position?.let(::selectionFrame)
        pill.hidden = frame == null || lens.lensView != null
        if (frame != null && lens.lensView == null) {
            if (animation is LensAnimation.Spring) {
                NSAnimationContext.runAnimationGroup(
                    changes = { context ->
                        context?.duration = PILL_DURATION
                        pill.animator().setFrame(frame)
                    },
                    completionHandler = null,
                )
            } else {
                pill.setFrame(frame)
            }
        }
        lens.update(frame, lifted, icons.map { LensContent(it, accentColor, textColor) }, pillColor, animation)
    }

    private fun move(
        value: Double,
        animated: Boolean,
    ) {
        position = value
        tintIcons()
        layoutContent(if (animated) LensAnimation.Spring(SELECTION_DURATION) else LensAnimation.Immediate)
    }

    private fun tintIcons() {
        val shown = position?.roundToInt() ?: selected
        icons.forEachIndexed { index, icon -> icon.contentTintColor = if (index == shown) accentColor else textColor }
    }

    private fun slotLeft(index: Int): Double {
        val width = content.bounds.useContents { size.width }
        return INSET + (width - 2 * INSET) * index / icons.size.coerceAtLeast(1)
    }

    private fun slotWidth(index: Int): Double = slotLeft(index + 1) - slotLeft(index)

    private fun slotMid(index: Int): Double = (slotLeft(index) + slotLeft(index + 1)) / 2

    private fun nearestSlot(x: Double): Int? = icons.indices.minByOrNull { abs(slotMid(it) - x) }

    private fun positionForCenter(x: Double): Double {
        for (index in 0 until icons.size - 1) {
            val mid = slotMid(index)
            val nextMid = slotMid(index + 1)
            if (x < nextMid) return index + maxOf(0.0, x - mid) / (nextMid - mid)
        }
        return (icons.size - 1).coerceAtLeast(0).toDouble()
    }

    private fun selectionFrame(value: Double): CValue<CGRect>? {
        if (icons.isEmpty()) return null
        val clamped = value.coerceIn(0.0, (icons.size - 1).toDouble())
        val lower = floor(clamped).toInt()
        val upper = minOf(lower + 1, icons.size - 1)
        val progress = clamped - lower
        val left = slotLeft(lower) + (slotLeft(upper) - slotLeft(lower)) * progress
        val width = slotWidth(lower) + (slotWidth(upper) - slotWidth(lower)) * progress
        return NSMakeRect(left, INSET, width, ITEM_HEIGHT)
    }

    private fun badge(): NSTextField = NSTextField.labelWithString("").apply {
        font = NSFont.systemFontOfSize(BADGE_FONT_SIZE, NSFontWeightBold)
        textColor = NSColor.whiteColor
        alignment = NSTextAlignmentCenter
        wantsLayer = true
        layer?.cornerRadius = BADGE_HEIGHT / 2
        layer?.masksToBounds = true
        hidden = true
    }

    // Adapted from Telegram for macOS's GlassSegmentView: the lens is the glass's sibling, so a lifted lens grows past the capsule.
    private fun NSView.fillsAndOverflows() {
        wantsLayer = true
        layer?.masksToBounds = false
        clipsToBounds = false
        autoresizingMask = NSViewWidthSizable or NSViewHeightSizable
    }

    companion object {
        val isSupported: Boolean
            get() = NSClassFromString("NSGlassEffectView") != null
    }
}

@OptIn(ExperimentalForeignApi::class)
private class BarContentView(
    private val bar: MacNavigationBar,
) : NSView(frame = NSMakeRect(0.0, 0.0, 0.0, 0.0)) {
    override fun isFlipped(): Boolean = true

    override fun layout() {
        super.layout()
        bar.layoutContent()
    }

    override fun hitTest(point: CValue<NSPoint>): NSView? = if (super.hitTest(point) == null) null else this

    override fun mouseDown(event: NSEvent) {
        bar.press(event)
    }
}

private const val HEIGHT = 48.0
private const val INSET = 4.0
private const val ITEM_HEIGHT = 40.0
private const val BADGE_HEIGHT = 20.0
private const val BADGE_PADDING = 4.0
private const val BADGE_TOP = 8.0
private const val BADGE_FONT_SIZE = 11.0
private const val SELECTION_DURATION = 0.4
private const val PILL_DURATION = 0.3
private const val DRAG_SLOP = 2.0
private const val EVENT_BUFFER = 16
