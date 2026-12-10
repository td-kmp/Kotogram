package com.xbot.kotogram.core.designsystem.appkit.lens

import com.xbot.kotogram.core.designsystem.appkit.lens.LensRuntime.Companion.respondsTo
import kotlinx.cinterop.CValue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.cstr
import kotlinx.cinterop.interpretObjCPointer
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.set
import kotlinx.cinterop.useContents
import platform.AppKit.NSColor
import platform.CoreGraphics.CGPathCreateWithRoundedRect
import platform.CoreGraphics.CGPathRelease
import platform.CoreGraphics.CGPointMake
import platform.CoreGraphics.CGRect
import platform.CoreGraphics.CGRectInset
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSValue
import platform.Foundation.setValue
import platform.Foundation.valueForKey
import platform.Foundation.valueWithBytes
import platform.Foundation.valueWithPoint
import platform.Foundation.valueWithRect
import platform.Foundation.valueWithSize
import platform.QuartzCore.CALayer
import platform.QuartzCore.CAShapeLayer
import platform.QuartzCore.CATransform3DMakeScale
import platform.QuartzCore.valueWithCATransform3D
import platform.darwin.NSObject
import kotlin.math.PI

// Adapted from Telegram for macOS's LensSurface: the lifted lens, glass with refraction, a rim highlight and a shadow, its content magnified through portals.
@OptIn(ExperimentalForeignApi::class)
internal class LensSurface private constructor(
    private val runtime: LensRuntime,
    private val backgroundFilter: NSObject,
    private val foregroundFilter: NSObject,
    private val highlightFilter: NSObject,
    private val backdropDisplacement: NSObject,
    private val contentDisplacement: NSObject,
) {
    val backdrop: CALayer = runtime.layer("CABackdropLayer")
    val surface = CALayer()
    val unlensedContent = CALayer()
    private val background = runtime.layer("CABackdropLayer")
    private val content = CALayer()
    private val foreground = runtime.layer("CABackdropLayer")
    private val contentMask = CAShapeLayer()
    private val backdropField = runtime.shape(displacement(), "lensBackdropField")
    private val contentField = runtime.shape(displacement(), "lensContentField")
    private val backgroundField = runtime.shape(output(), "lensBackgroundField")
    private val foregroundField = runtime.shape(output(), "lensForegroundField")
    private val highlight = runtime.shape(highlightEffect(), "lensHighlight")
    private val portals = mutableMapOf<CALayer, Pair<LensPortal, LensPortal>>()

    init {
        highlightFilter.setValue(colorMatrix(HighlightMatrix), forKey = "inputColorMatrix")
        highlightFilter.setValue(1.0, forKey = "inputClamp")
        highlight.filters = [highlightFilter]
        name(backgroundFilter, "lensBackground", backgroundField)
        name(foregroundFilter, "lensForeground", foregroundField)
        name(backdropDisplacement, "lensBackdrop", backdropField)
        name(contentDisplacement, "lensContent", contentField)
        setUpBackground()
        ForegroundValues.forEach { (key, value) -> foregroundFilter.setValue(value, forKey = key) }
        backdropDisplacement.setValue(0.0, forKey = "inputAmount")
        contentDisplacement.setValue(0.0, forKey = "inputAmount")
        backdrop.filters = [backdropDisplacement]
        background.filters = [backgroundFilter]
        content.filters = [contentDisplacement]
        foreground.filters = [foregroundFilter]
        backdrop.addSublayer(backdropField)
        background.addSublayer(backgroundField)
        content.addSublayer(contentField)
        foreground.addSublayer(foregroundField)
        contentField.zPosition = -1.0
        for (layer in listOf(surface, content, contentMask, unlensedContent)) {
            layer.anchorPoint = CGPointMake(0.0, 0.0)
            layer.masksToBounds = false
        }
        content.mask = contentMask
        contentMask.fillColor = NSColor.blackColor.CGColor
        for (layer in listOf(background, content, foreground, highlight)) surface.addSublayer(layer)
    }

    private fun name(
        filter: NSObject,
        name: String,
        field: CALayer,
    ) {
        filter.setValue(name, forKey = "name")
        filter.setValue(field.name, forKey = "inputSourceSublayerName")
    }

    fun update(
        frame: CValue<CGRect>,
        progress: Double,
        canvasWidth: Double,
        canvasHeight: Double,
        sources: List<LensSource>,
        scale: Double,
        animation: LensAnimation,
    ) {
        val width = frame.useContents { size.width }
        val height = frame.useContents { size.height }
        val radius = height / 2
        val bounds = CGRectMake(0.0, 0.0, width, height)
        val fieldBounds = CGRectInset(bounds, -RENDER_OUTSET, -RENDER_OUTSET)
        val fieldOrigin = CGPointMake(-RENDER_OUTSET, -RENDER_OUTSET)
        unlensedContent.frame = CGRectMake(0.0, 0.0, canvasWidth, canvasHeight)
        animation.frame(backdrop, CGRectInset(frame, -RENDER_OUTSET, -RENDER_OUTSET), fieldOrigin)
        animation.frame(surface, frame)
        for (layer in listOf(backdrop, background, foreground, highlight)) animation.update(layer, "opacity", progress)
        for (layer in listOf(content, contentMask)) {
            animation.frame(layer, bounds)
            layer.contentsScale = scale
        }
        for (layer in listOf(background, foreground)) {
            animation.frame(layer, fieldBounds, fieldOrigin)
            layer.contentsScale = scale
        }
        for (field in listOf(backdropField, backgroundField, contentField, foregroundField, highlight)) {
            animation.frame(field, fieldBounds, fieldOrigin)
            field.contentsScale = scale
            (field.sublayers?.firstOrNull() as? CALayer)?.let { shape ->
                animation.frame(shape, bounds)
                animation.update(shape, "cornerRadius", radius)
                shape.contentsScale = scale
            }
        }
        for (layer in listOf(backdrop, background, foreground)) layer.setValue(scale, forKey = "scale")
        val path = CGPathCreateWithRoundedRect(bounds, radius, radius, null)
        animation.update(contentMask, "path", interpretObjCPointer<Any>(path!!.rawValue))
        CGPathRelease(path)
        animation.update(backdrop, "filters.lensBackdrop.inputAmount", BACKDROP_DISPLACEMENT * progress)
        animation.update(backdropField, "effect.height", canvasHeight * BACKDROP_HEIGHT)
        animation.update(background, "$BACKGROUND.inputInnerRefractionAmount", INNER_REFRACTION * radius)
        animation.update(background, "$BACKGROUND.inputInnerRefractionHeight", INNER_REFRACTION_HEIGHT * radius)
        animation.update(background, "$BACKGROUND.inputShadowAmount", SHADOW_AMOUNT * radius)
        animation.update(content, "filters.lensContent.inputAmount", CONTENT_DISPLACEMENT * radius * progress)
        animation.update(contentField, "effect.height", CONTENT_HEIGHT * radius)
        animation.update(foreground, "$FOREGROUND.inputAberrationAmount", height / ABERRATION_DIVISOR)
        animation.update(foreground, "$FOREGROUND.inputAberrationOffset", radius / ABERRATION_OFFSET_DIVISOR)
        animation.update(foreground, "$FOREGROUND.inputEdgeStart", EDGE_START * radius)
        updatePortals(sources, frame, progress, animation)
    }

    private fun updatePortals(
        sources: List<LensSource>,
        frame: CValue<CGRect>,
        progress: Double,
        animation: LensAnimation,
    ) {
        val layers = sources.map { it.layer }.toSet()
        portals.keys.filter { it !in layers }.forEach { removed ->
            portals.remove(removed)?.let { pair ->
                pair.first.remove()
                pair.second.remove()
            }
        }
        val frameX = frame.useContents { origin.x }
        val frameY = frame.useContents { origin.y }
        sources.forEachIndexed { index, source ->
            val pair = portals.getOrPut(source.layer) {
                LensPortal(source.layer, runtime) to LensPortal(source.layer, runtime)
            }
            pair.first.updateTint(source.lensedTint)
            pair.second.updateTint(source.unlensedTint)
            val lensed = pair.first.layer
            val original = pair.second.layer
            content.insertSublayer(lensed, atIndex = (index + 1).toUInt())
            unlensedContent.insertSublayer(original, atIndex = index.toUInt())
            original.frame = source.frame
            original.bounds = source.bounds
            val magnification = 1 + MAGNIFICATION * progress
            val midX = source.frame.useContents { origin.x + size.width / 2 }
            val midY = source.frame.useContents { origin.y + size.height / 2 }
            val x = source.centerX + (midX - source.centerX) * magnification - frameX
            val y = source.centerY + (midY - source.centerY) * magnification - frameY
            animation.update(lensed, "bounds", NSValue.valueWithRect(source.bounds))
            animation.update(lensed, "position", NSValue.valueWithPoint(CGPointMake(x, y)))
            val transform = CATransform3DMakeScale(magnification, magnification, 1.0)
            animation.update(lensed, "transform", NSValue.valueWithCATransform3D(transform))
        }
    }

    fun remove() {
        portals.values.forEach { pair ->
            pair.first.remove()
            pair.second.remove()
        }
        portals.clear()
        backdrop.removeFromSuperlayer()
        unlensedContent.removeFromSuperlayer()
        surface.removeFromSuperlayer()
    }

    private fun setUpBackground() {
        val keys = (backgroundFilter.valueForKey("inputKeys") as? List<*>)
            ?.filterIsInstance<String>()
            ?.toSet()
            .orEmpty()
        fun set(
            key: String,
            value: Any?,
        ) {
            if (key in keys) backgroundFilter.setValue(value, forKey = key)
        }
        BackgroundZeros.forEach { set(it, 0.0) }
        BackgroundOnes.forEach { set(it, 1.0) }
        set("inputFaceColorMatrixFillColor", interpretObjCPointer<Any>(NSColor.clearColor.CGColor!!.rawValue))
        set("inputShadowColorMatrixFillColor", interpretObjCPointer<Any>(NSColor.blackColor.CGColor!!.rawValue))
        set("inputShadowOffset", NSValue.valueWithSize(CGSizeMake(0.0, SHADOW_OFFSET)))
        BackgroundValues.forEach { (key, value) -> set(key, value) }
    }

    private fun displacement(): NSObject = runtime.effect("CASDFGlassDisplacementEffect").apply {
        setValue(1.0, forKey = "curvature")
        setValue(0.0, forKey = "angle")
        setValue(0.0, forKey = "maskOffset")
    }

    private fun output(): NSObject = runtime.effect("CASDFOutputEffect").apply {
        setValue(OUTPUT_MINIMUM, forKey = "minimum")
        setValue(RENDER_OUTSET, forKey = "maximum")
    }

    private fun highlightEffect(): NSObject = runtime.effect("CASDFKeyFillHighlightEffect").apply {
        val white = interpretObjCPointer<Any>(NSColor.whiteColor.CGColor!!.rawValue)
        setValue(white, forKey = "keyColor")
        setValue(white, forKey = "fillColor")
        HighlightValues.forEach { (key, value) -> if (respondsTo(key)) setValue(value, forKey = key) }
    }

    companion object {
        const val RENDER_OUTSET = 32.0

        val ForegroundInputs: Set<String> = setOf(
            "inputSourceSublayerName", "inputRefractionAmount", "inputRefractionHeight", "inputRefractionOffset",
            "inputAberrationAmount", "inputAberrationHeight", "inputAberrationOffset", "inputAberrationAngle",
            "inputEdgeStart", "inputEdgeEnd", "inputEdgeOpacityStart", "inputEdgeOpacityEnd",
        )

        val RequiredBackgroundInputs: Set<String> = setOf(
            "inputSourceSublayerName", "inputInnerRefractionAmount", "inputInnerRefractionHeight",
            "inputOuterRefractionAmount", "inputOuterRefractionHeight", "inputRefractionOpacity",
            "inputBlurRadius", "inputBlurOpacity0", "inputBlurOpacity1", "inputBlurOpacity2", "inputBlurOpacity3",
            "inputFaceOpacity", "inputFaceColorMatrixWhite", "inputFaceColorMatrixBlack",
            "inputFaceColorMatrixSaturation", "inputFaceColorMatrixFillColor", "inputBleedOpacity",
            "inputShadowOffset", "inputShadowAmount",
            "inputShadowHeight", "inputShadowOpacity", "inputShadowColorMatrixFillColor", "inputShadowRadius",
        )

        fun create(runtime: LensRuntime): LensSurface? = LensSurface(
            runtime = runtime,
            backgroundFilter = runtime.filter("glassBackground", RequiredBackgroundInputs) ?: return null,
            foregroundFilter = runtime.filter("glassForeground", ForegroundInputs) ?: return null,
            highlightFilter = runtime.filter("vibrantColorMatrix", setOf("inputColorMatrix", "inputClamp"))
                ?: return null,
            backdropDisplacement = runtime.filter("displacementMap", setOf("inputAmount", "inputSourceSublayerName"))
                ?: return null,
            contentDisplacement = runtime.filter("displacementMap", setOf("inputAmount", "inputSourceSublayerName"))
                ?: return null,
        )

        fun colorMatrix(values: List<Float>): NSValue = memScoped {
            val matrix = allocArray<FloatVar>(values.size)
            values.forEachIndexed { index, value -> matrix[index] = value }
            NSValue.valueWithBytes(matrix, objCType = "{CAColorMatrix=ffffffffffffffffffff}".cstr.ptr)
        }
    }
}

internal class LensSource(
    val layer: CALayer,
    val frame: CValue<CGRect>,
    val bounds: CValue<CGRect>,
    val centerX: Double,
    val centerY: Double,
    val lensedTint: NSColor?,
    val unlensedTint: NSColor?,
)

// Copied from Telegram for macOS's LensSurface: the values its glass filters are set to.
private val HighlightMatrix = [
    1.1201999f, -0.1894f, -0.019f, 0f, 0.1471f,
    -0.0563f, 0.98709995f, -0.0191f, 0f, 0.1471f,
    -0.0563f, -0.1893f, 1.1574f, 0f, 0.1471f,
    0f, 0f, 0f, 1f, 0f,
]

private val HighlightValues: Map<String, Double> = mapOf(
    "keyHeight" to 1.0, "fillHeight" to 1.0, "keyAngle" to 0.0, "fillAngle" to PI,
    "keySpread" to 1.396263401595464, "fillSpread" to 1.396263401595464,
    "keyAmount" to 0.5, "fillAmount" to 0.5, "diffuseAmountScale" to 0.15, "curvature" to 0.75,
)

private val BackgroundZeros = [
    "inputOuterRefractionAmount", "inputOuterRefractionHeight", "inputRefractionOpacity", "inputBlurRadius",
    "inputBlurOpacity0", "inputBlurOpacity1", "inputBlurOpacity2", "inputBlurOpacity3",
    "inputFaceColorMatrixBlack", "inputBleedOpacity", "inputShadowHeight",
    "inputBlurFillLightenOpacity", "inputBlurFillDarkenOpacity", "inputBlurFillNormalOpacity",
]

private val BackgroundOnes = [
    "inputFaceOpacity", "inputFaceColorMatrixWhite", "inputFaceColorMatrixSaturation",
    "inputFaceColorMatrixMaxLuma", "inputFaceColorMatrixMaxLumaSDR",
]

private val BackgroundValues: Map<String, Double> = mapOf(
    "inputShadowOpacity" to 0.001, "inputShadowRadius" to 8.0, "inputRingShadowOffset" to 8.0,
    "inputRingShadowStrokeWidth" to 4.0, "inputRingShadowBlurRadius" to 3.0, "inputRingShadowOpacity" to 0.1,
    "inputKeyFillHighlightHeight" to 1.0, "inputKeyFillHighlightAngle" to PI / 2,
    "inputKeyFillHighlightSpread" to PI / 2, "inputKeyFillHighlightSpreadSDR" to PI * 2 / 3,
    "inputKeyFillHighlightAmount" to 0.5, "inputKeyFillHighlightEffectOffset" to -1.0,
    "inputKeyFillHighlightColorBias" to -0.3,
)

private val ForegroundValues: Map<String, Double> = mapOf(
    "inputRefractionAmount" to 0.0,
    "inputRefractionHeight" to 0.0,
    "inputRefractionOffset" to 0.0,
    "inputAberrationHeight" to 0.0,
    "inputAberrationAngle" to -PI / 12,
    "inputEdgeEnd" to 0.0,
    "inputEdgeOpacityStart" to 1.0,
    "inputEdgeOpacityEnd" to 0.0,
)

private const val BACKGROUND = "filters.lensBackground"
private const val FOREGROUND = "filters.lensForeground"
private const val OUTPUT_MINIMUM = -10000.0
private const val SHADOW_OFFSET = 7.0
private const val BACKDROP_DISPLACEMENT = 9.0
private const val BACKDROP_HEIGHT = 0.75
private const val INNER_REFRACTION = -0.3
private const val INNER_REFRACTION_HEIGHT = 0.2
private const val SHADOW_AMOUNT = 0.5
private const val CONTENT_DISPLACEMENT = -0.4
private const val CONTENT_HEIGHT = 0.32
private const val ABERRATION_DIVISOR = 19.0
private const val ABERRATION_OFFSET_DIVISOR = 0.9
private const val EDGE_START = -0.4
private const val MAGNIFICATION = 0.1
