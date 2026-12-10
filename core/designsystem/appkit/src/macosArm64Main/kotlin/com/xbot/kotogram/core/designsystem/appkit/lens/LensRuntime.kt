package com.xbot.kotogram.core.designsystem.appkit.lens

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.interpretObjCPointer
import kotlinx.cinterop.objcPtr
import platform.CoreGraphics.CGPointMake
import platform.Foundation.NSClassFromString
import platform.Foundation.NSSelectorFromString
import platform.Foundation.setValue
import platform.Foundation.valueForKey
import platform.QuartzCore.CALayer
import platform.darwin.NSObject

// Adapted from Telegram for macOS's LensRuntime: macOS 26's private CoreAnimation classes and filters the lens is drawn with, or none if any is missing.
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal class LensRuntime private constructor(
    private val filterClass: NSObject,
) {
    fun layer(name: String): CALayer {
        val layer = checkNotNull(classOf(name)?.performSelector(NSSelectorFromString("layer")) as? CALayer)
        layer.anchorPoint = CGPointMake(0.0, 0.0)
        layer.masksToBounds = false
        return layer
    }

    // Workaround: the private effects have no factory but `new`, whose reference is kept for the effect's life.
    fun effect(name: String): NSObject =
        checkNotNull(classOf(name)?.performSelector(NSSelectorFromString("new")) as? NSObject)

    @Suppress("ReturnCount")
    fun filter(
        name: String,
        inputs: Set<String>,
    ): NSObject? {
        val filter =
            filterClass.performSelector(NSSelectorFromString("filterWithName:"), withObject = name) as? NSObject
                ?: return null
        if (!filter.respondsToSelector(NSSelectorFromString("inputKeys"))) return null
        val keys = (filter.valueForKey("inputKeys") as? List<*>)?.filterIsInstance<String>()?.toSet() ?: return null
        return filter.takeIf { keys.containsAll(inputs) }
    }

    fun shape(
        effect: NSObject,
        name: String,
    ): CALayer {
        val field = layer("CASDFLayer")
        field.name = name
        field.setValue(effect, forKey = "effect")
        field.setValue(0.0, forKey = "smoothness")
        val element = layer("CASDFElementLayer")
        element.setValue("bounds", forKey = "mode")
        element.setValue("union", forKey = "operation")
        field.addSublayer(element)
        return field
    }

    companion object {
        val shared: LensRuntime? by lazy { create() }

        // Workaround: Kotlin/Native won't cast a class to NSObjectProtocol, though a class answers NSObject's messages.
        private fun classOf(name: String): NSObject? =
            NSClassFromString(name)?.let { interpretObjCPointer<NSObject>(it.objcPtr()) }

        @Suppress("ReturnCount")
        private fun create(): LensRuntime? {
            val layers = ["CABackdropLayer", "CAPortalLayer", "CASDFLayer", "CASDFElementLayer"]
            val effects = ["CASDFOutputEffect", "CASDFGlassDisplacementEffect", "CASDFKeyFillHighlightEffect"]
            if ((layers + effects).any { classOf(it) == null }) return null
            val filterClass = classOf("CAFilter") ?: return null
            val runtime = LensRuntime(filterClass)
            val setters = mapOf(
                "CABackdropLayer" to ["scale"],
                "CAPortalLayer" to ["sourceLayer", "hidesSourceLayer", "matchesPosition", "matchesTransform"],
                "CASDFLayer" to ["effect", "smoothness"],
                "CASDFElementLayer" to ["mode", "operation"],
            )
            if (setters.any { !runtime.layer(it.key).respondsToAll(it.value) }) return null
            val effectSetters = mapOf(
                "CASDFOutputEffect" to ["minimum", "maximum"],
                "CASDFGlassDisplacementEffect" to ["height", "curvature", "angle", "maskOffset"],
                "CASDFKeyFillHighlightEffect" to ["keyColor", "fillColor", "keyHeight", "fillHeight", "curvature"],
            )
            if (effectSetters.any { !runtime.effect(it.key).respondsToAll(it.value) }) return null
            val filters = mapOf(
                "glassBackground" to LensSurface.RequiredBackgroundInputs,
                "glassForeground" to LensSurface.ForegroundInputs,
                "gaussianBlur" to setOf("inputRadius", "inputNormalizeEdges"),
                "vibrantColorMatrix" to setOf("inputColorMatrix", "inputClamp"),
                "colorMatrix" to LensPortal.ColorMatrixInputs,
                "displacementMap" to setOf("inputAmount", "inputSourceSublayerName"),
            )
            if (filters.any { runtime.filter(it.key, it.value) == null }) return null
            return runtime
        }

        fun NSObject.respondsTo(key: String): Boolean =
            respondsToSelector(NSSelectorFromString("set" + key.replaceFirstChar { it.uppercase() } + ":"))

        private fun NSObject.respondsToAll(keys: List<String>): Boolean = keys.all { respondsTo(it) }
    }
}
