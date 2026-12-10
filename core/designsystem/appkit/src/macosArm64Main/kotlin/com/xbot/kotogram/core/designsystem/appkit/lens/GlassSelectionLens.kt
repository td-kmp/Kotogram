package com.xbot.kotogram.core.designsystem.appkit.lens

import kotlinx.cinterop.CValue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.AppKit.NSColor
import platform.AppKit.NSView
import platform.AppKit.NSWindowBelow
import platform.AppKit.NSWorkspace
import platform.AppKit.accessibilityDisplayShouldReduceMotion
import platform.AppKit.accessibilityDisplayShouldReduceTransparency
import platform.CoreGraphics.CGRect
import platform.CoreGraphics.CGRectInset
import platform.QuartzCore.CACurrentMediaTime
import platform.darwin.DISPATCH_TIME_NOW
import platform.darwin.dispatch_after
import platform.darwin.dispatch_get_main_queue
import platform.darwin.dispatch_time
import kotlin.math.abs

// Adapted from Telegram for macOS's GlassSelectionLens: the lens lifts on a press, travels where it is dragged, and drops at least 0.35 s after it lifted.
@OptIn(ExperimentalForeignApi::class)
internal class GlassSelectionLens(
    private val host: NSView,
) {
    var lensView: GlassLensView? = null
        private set
    private var request: Request? = null
    private var liftStartedAt: Double? = null
    private var restingSelection: CValue<CGRect>? = null
    private var travelToken = 0
    private var traveling = false
    private var dropToken = 0
    private var dropping = false

    val liftsOnPress: Boolean
        get() = lensView != null && !NSWorkspace.sharedWorkspace.accessibilityDisplayShouldReduceMotion

    fun updateMode(content: List<NSView>): Boolean {
        val enabled = !NSWorkspace.sharedWorkspace.accessibilityDisplayShouldReduceTransparency &&
            LensRuntime.shared != null
        if (enabled == (lensView != null)) return false
        settle()
        lensView?.let { lens ->
            lens.reset()
            content.forEach { host.addSubview(it, positioned = NSWindowBelow, relativeTo = lens) }
            lens.removeFromSuperview()
            lensView = null
        }
        if (enabled) {
            GlassLensView.make()?.let { lens ->
                lensView = lens
                host.addSubview(lens)
                lens.setFrame(host.bounds)
                lens.contentView.setFrame(host.bounds)
                content.forEach { lens.contentView.addSubview(it) }
            }
        }
        return true
    }

    @Suppress("ReturnCount")
    fun update(
        selection: CValue<CGRect>?,
        lifted: Boolean,
        sources: List<LensContent>,
        tint: NSColor,
        animation: LensAnimation,
    ) {
        request = Request(selection, sources, tint)
        if (lensView == null) return
        if (lifted && liftsOnPress) {
            lift(selection, animation)
            return
        }
        val started = liftStartedAt
        if (started != null) {
            release(selection, animation, started)
            return
        }
        render(selection, lifted = false, animation)
    }

    private fun lift(
        selection: CValue<CGRect>?,
        animation: LensAnimation,
    ) {
        dropping = false
        dropToken += 1
        if (liftStartedAt == null) {
            liftStartedAt = CACurrentMediaTime()
            val resting = restingSelection
            if (resting != null && selection != null && abs(resting.midX() - selection.midX()) > 1) {
                render(resting, lifted = true, LensAnimation.Spring(GROW_DURATION))
                traveling = true
                val token = ++travelToken
                after(TRAVEL_DELAY) {
                    if (travelToken != token || !traveling) return@after
                    traveling = false
                    if (liftStartedAt !=
                        null
                    ) render(request?.selection, lifted = true, LensAnimation.Spring(TRAVEL_DURATION))
                }
                return
            }
        }
        if (!traveling) render(selection, lifted = true, animation)
    }

    private fun release(
        selection: CValue<CGRect>?,
        animation: LensAnimation,
        started: Double,
    ) {
        val remaining = MINIMUM_LIFT - (CACurrentMediaTime() - started)
        if (remaining > 0) {
            if (dropping) return
            if (!traveling) render(selection, lifted = true, LensAnimation.Spring(TRAVEL_DURATION))
            dropping = true
            val token = ++dropToken
            after(remaining) {
                if (dropToken != token || !dropping) return@after
                dropping = false
                liftStartedAt = null
                render(request?.selection, lifted = false, LensAnimation.Spring(DROP_DURATION))
            }
            return
        }
        traveling = false
        travelToken += 1
        liftStartedAt = null
        render(selection, lifted = false, animation as? LensAnimation.Spring ?: LensAnimation.Spring(DROP_DURATION))
    }

    @Suppress("ReturnCount")
    private fun render(
        selection: CValue<CGRect>?,
        lifted: Boolean,
        animation: LensAnimation,
    ) {
        val lens = lensView ?: return
        val current = request ?: return
        lens.setFrame(host.bounds)
        lens.contentView.setFrame(host.bounds)
        if (selection == null || selection.useContents { size.width <= 0 || size.height <= 0 }) {
            lens.reset()
            return
        }
        val inLens = host.convertRect(selection, toView = lens.contentView)
        val frame = if (lifted) {
            CGRectInset(inLens, -LIFT_OUTSET_X, -LIFT_OUTSET_Y)
        } else {
            restingSelection = selection
            inLens
        }
        lens.update(
            lensFrame = frame,
            interactionProgress = if (lifted) 1.0 else 0.0,
            scale = host.window?.backingScaleFactor ?: DEFAULT_SCALE,
            animation = animation,
            restingBlurRadius = RESTING_BLUR_RADIUS,
            restingTint = current.tint,
            sources = current.sources,
        )
    }

    private fun settle() {
        traveling = false
        travelToken += 1
        dropping = false
        dropToken += 1
        liftStartedAt = null
        restingSelection = null
    }

    private fun after(
        seconds: Double,
        block: () -> Unit,
    ) {
        dispatch_after(
            dispatch_time(DISPATCH_TIME_NOW, (seconds * NANOS_PER_SECOND).toLong()),
            dispatch_get_main_queue(),
            block,
        )
    }

    private fun CValue<CGRect>.midX(): Double = useContents { origin.x + size.width / 2 }

    private class Request(
        val selection: CValue<CGRect>?,
        val sources: List<LensContent>,
        val tint: NSColor,
    )
}

private const val GROW_DURATION = 0.3
private const val TRAVEL_DELAY = 0.1
private const val TRAVEL_DURATION = 0.4
private const val MINIMUM_LIFT = 0.35
private const val DROP_DURATION = 0.45
private const val RESTING_BLUR_RADIUS = 16.0
private const val LIFT_OUTSET_X = 10.0
private const val LIFT_OUTSET_Y = 8.0
private const val DEFAULT_SCALE = 2.0
private const val NANOS_PER_SECOND = 1_000_000_000.0
