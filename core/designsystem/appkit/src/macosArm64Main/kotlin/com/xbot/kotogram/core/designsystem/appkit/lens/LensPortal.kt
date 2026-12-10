package com.xbot.kotogram.core.designsystem.appkit.lens

import platform.AppKit.NSColor
import platform.CoreGraphics.CGPointMake
import platform.Foundation.setValue
import platform.QuartzCore.CALayer

// Adapted from Telegram for macOS's LensPortal: a copy of a source layer, painted one colour by its shape when tinted.
internal class LensPortal(
    source: CALayer,
    private val runtime: LensRuntime,
) {
    val layer: CALayer = runtime.layer("CAPortalLayer").apply {
        anchorPoint = CGPointMake(HALF, HALF)
        setValue(source, forKey = "sourceLayer")
        setValue(true, forKey = "hidesSourceLayer")
        setValue(false, forKey = "matchesPosition")
        setValue(false, forKey = "matchesTransform")
    }
    private var tint: NSColor? = null

    fun updateTint(color: NSColor?) {
        if (tint == color) return
        tint = color
        val filter = color?.let { runtime.filter("colorMatrix", ColorMatrixInputs) }
        if (color == null || filter == null) {
            layer.filters = null
            return
        }
        val alpha = color.alphaComponent.toFloat()
        val red = color.redComponent.toFloat() * alpha
        val green = color.greenComponent.toFloat() * alpha
        val blue = color.blueComponent.toFloat() * alpha
        val matrix = [
            0f, 0f, 0f, red, 0f,
            0f, 0f, 0f, green, 0f,
            0f, 0f, 0f, blue, 0f,
            0f, 0f, 0f, alpha, 0f,
        ]
        filter.setValue(LensSurface.colorMatrix(matrix), forKey = "inputColorMatrix")
        filter.setValue(true, forKey = "inputPremultipliedValues")
        layer.filters = [filter]
    }

    fun remove() {
        layer.setValue(null, forKey = "sourceLayer")
        layer.removeFromSuperlayer()
    }

    companion object {
        val ColorMatrixInputs = setOf("inputColorMatrix", "inputPremultipliedValues")
    }
}

private const val HALF = 0.5
