package com.xbot.kotogram.core.designsystem.appkit.lens

import kotlinx.cinterop.CValue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.interpretObjCPointer
import kotlinx.cinterop.useContents
import platform.AppKit.NSColor
import platform.AppKit.NSColorSpace
import platform.AppKit.NSView
import platform.CoreGraphics.CGPathAddRect
import platform.CoreGraphics.CGPathAddRoundedRect
import platform.CoreGraphics.CGPathCreateMutable
import platform.CoreGraphics.CGPathRelease
import platform.CoreGraphics.CGPointMake
import platform.CoreGraphics.CGRect
import platform.CoreGraphics.CGRectInset
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGRectUnion
import platform.Foundation.NSMakeRect
import platform.Foundation.setValue
import platform.QuartzCore.CALayer
import platform.QuartzCore.CAShapeLayer
import platform.QuartzCore.CATransaction
import platform.QuartzCore.kCAFillRuleEvenOdd
import platform.darwin.DISPATCH_TIME_NOW
import platform.darwin.dispatch_after
import platform.darwin.dispatch_get_main_queue
import platform.darwin.dispatch_time

// Adapted from Telegram for macOS's LiquidGlassLensView: the resting backdrop, and the lifted surface over its content while pressed.
@OptIn(ExperimentalForeignApi::class)
internal class GlassLensView private constructor(
    private val runtime: LensRuntime,
) : NSView(frame = NSMakeRect(0.0, 0.0, 0.0, 0.0)) {
    val contentView = FlippedView()
    private val backdropView = FlippedView()
    private val contentClipView = FlippedView()
    private val unlensedView = FlippedView()
    private val surfaceView = FlippedView()
    private val contentMask = CAShapeLayer()
    private var surface: LensSurface? = null
    private var resting: RestingBackdrop? = null
    private var lastFrame: CValue<CGRect>? = null
    private var progress = 0.0
    private var generation = 0

    override fun isFlipped(): Boolean = true

    init {
        wantsLayer = true
        layer?.masksToBounds = false
        autoresizesSubviews = false
        for (view in listOf(backdropView, contentClipView, contentView, unlensedView, surfaceView)) {
            view.wantsLayer = true
            view.layer?.masksToBounds = false
            view.autoresizesSubviews = false
            view.clipsToBounds = false
        }
        clipsToBounds = false
        for (view in listOf(backdropView, contentClipView, unlensedView, surfaceView)) addSubview(view)
        contentClipView.addSubview(contentView)
        contentMask.anchorPoint = CGPointMake(0.0, 0.0)
        contentMask.fillRule = kCAFillRuleEvenOdd
        contentMask.fillColor = NSColor.blackColor.CGColor
    }

    @Suppress("CyclomaticComplexMethod", "LongMethod")
    fun update(
        lensFrame: CValue<CGRect>,
        interactionProgress: Double,
        scale: Double,
        animation: LensAnimation,
        restingBlurRadius: Double,
        restingTint: NSColor,
        sources: List<LensContent>,
    ) {
        val nextProgress = interactionProgress.coerceIn(0.0, 1.0)
        val previous = lastFrame
        lastFrame = lensFrame
        progress = nextProgress
        generation += 1
        val visible = sources.filter {
            !it.view.isHiddenOrHasHiddenAncestor() && it.view.isDescendantOf(contentView)
        }.mapNotNull { source ->
            val view = source.view
            val layer = view.layer ?: return@mapNotNull null
            val frame = view.convertRect(view.bounds, toView = contentView)
            LensSource(
                layer = layer,
                frame = frame,
                bounds = view.bounds,
                centerX = frame.useContents { origin.x + size.width / 2 },
                centerY = frame.useContents { origin.y + size.height / 2 },
                lensedTint = source.lensedTint?.colorUsingColorSpace(NSColorSpace.sRGBColorSpace),
                unlensedTint = source.unlensedTint?.colorUsingColorSpace(NSColorSpace.sRGBColorSpace),
            )
        }
        CATransaction.begin()
        CATransaction.setDisableActions(true)
        contentClipView.setFrame(bounds)
        unlensedView.setFrame(bounds)
        val renderBounds =
            CGRectInset(CGRectUnion(bounds, lensFrame), -LensSurface.RENDER_OUTSET, -LensSurface.RENDER_OUTSET)
        for (view in listOf(backdropView, surfaceView)) {
            view.setFrame(renderBounds)
            view.setBounds(renderBounds)
        }
        contentView.setFrame(bounds)
        contentMask.frame = bounds
        contentMask.contentsScale = scale
        val width = bounds.useContents { size.width }
        val height = bounds.useContents { size.height }
        if (restingBlurRadius > 0) {
            val backdrop = resting ?: RestingBackdrop(runtime).also { created ->
                resting = created
                backdropView.layer?.insertSublayer(created.layer, atIndex = 0u)
                created.update(
                    previous ?: lensFrame,
                    1 - nextProgress,
                    restingBlurRadius,
                    restingTint,
                    scale,
                    LensAnimation.Immediate,
                )
            }
            backdrop.update(lensFrame, 1 - nextProgress, restingBlurRadius, restingTint, scale, animation)
        }
        if (nextProgress > 0 && surface == null) {
            LensSurface.create(runtime)?.let { created ->
                surface = created
                backdropView.layer?.addSublayer(created.backdrop)
                unlensedView.layer?.addSublayer(created.unlensedContent)
                surfaceView.layer?.addSublayer(created.surface)
                val initial = previous ?: lensFrame
                created.update(initial, 0.0, width, height, visible, scale, LensAnimation.Immediate)
                setMaskPath(initial, LensAnimation.Immediate)
                created.unlensedContent.mask = contentMask
            }
        }
        surface?.let {
            it.update(lensFrame, nextProgress, width, height, visible, scale, animation)
            setMaskPath(lensFrame, animation)
        }
        CATransaction.commit()
        if (nextProgress == 0.0 && surface != null) {
            val token = generation
            val delay = (animation.duration * NANOS_PER_SECOND).toLong()
            dispatch_after(dispatch_time(DISPATCH_TIME_NOW, delay), dispatch_get_main_queue()) {
                if (generation == token && progress == 0.0) removeSurface()
            }
        }
    }

    private fun setMaskPath(
        frame: CValue<CGRect>,
        animation: LensAnimation,
    ) {
        val path = CGPathCreateMutable()
        CGPathAddRect(path, null, CGRectInset(CGRectUnion(bounds, frame), -MASK_OUTSET, -MASK_OUTSET))
        val radius = frame.useContents { size.height / 2 }
        CGPathAddRoundedRect(path, null, frame, radius, radius)
        animation.update(contentMask, "path", interpretObjCPointer<Any>(path!!.rawValue))
        CGPathRelease(path)
    }

    fun reset() {
        generation += 1
        lastFrame = null
        progress = 0.0
        removeSurface()
        resting?.remove()
        resting = null
    }

    private fun removeSurface() {
        CATransaction.begin()
        CATransaction.setDisableActions(true)
        contentMask.removeAllAnimations()
        surface?.remove()
        surface = null
        CATransaction.commit()
    }

    companion object {
        fun make(): GlassLensView? = LensRuntime.shared?.let(::GlassLensView)
    }
}

// Adapted from Telegram for macOS's LensRestingBackdrop: the blurred, tinted pill the selection rests on.
@OptIn(ExperimentalForeignApi::class)
private class RestingBackdrop(
    runtime: LensRuntime,
) {
    val layer = CALayer()
    private val backdrop = runtime.layer("CABackdropLayer")
    private val tint = CALayer()

    init {
        runtime.filter("gaussianBlur", setOf("inputRadius", "inputNormalizeEdges"))?.let { blur ->
            blur.setValue("lensRestingBlur", forKey = "name")
            blur.setValue(true, forKey = "inputNormalizeEdges")
            backdrop.filters = [blur]
        }
        layer.anchorPoint = CGPointMake(0.0, 0.0)
        layer.masksToBounds = true
        tint.anchorPoint = CGPointMake(0.0, 0.0)
        layer.addSublayer(backdrop)
        layer.addSublayer(tint)
    }

    fun update(
        frame: CValue<CGRect>,
        opacity: Double,
        blurRadius: Double,
        tintColor: NSColor,
        scale: Double,
        animation: LensAnimation,
    ) {
        val bounds = frame.useContents { CGRectMake(0.0, 0.0, size.width, size.height) }
        animation.frame(layer, frame)
        animation.update(layer, "cornerRadius", frame.useContents { size.height / 2 })
        animation.update(layer, "opacity", opacity)
        for (child in listOf(backdrop, tint)) {
            animation.frame(child, bounds)
            child.contentsScale = scale
        }
        layer.contentsScale = scale
        backdrop.setValue(scale, forKey = "scale")
        backdrop.setValue(blurRadius, forKeyPath = "filters.lensRestingBlur.inputRadius")
        tint.backgroundColor = tintColor.CGColor
    }

    fun remove() {
        layer.removeAllAnimations()
        layer.removeFromSuperlayer()
    }
}

private const val NANOS_PER_SECOND = 1_000_000_000.0
private const val MASK_OUTSET = 128.0
