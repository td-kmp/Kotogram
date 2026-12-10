package com.xbot.kotogram.core.designsystem.appkit.lens

import kotlinx.cinterop.CValue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGPoint
import platform.CoreGraphics.CGPointMake
import platform.CoreGraphics.CGRect
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSValue
import platform.Foundation.setValue
import platform.Foundation.valueForKeyPath
import platform.Foundation.valueWithPoint
import platform.Foundation.valueWithRect
import platform.QuartzCore.CABasicAnimation
import platform.QuartzCore.CALayer
import platform.QuartzCore.CAMediaTimingFunction
import platform.QuartzCore.CASpringAnimation
import platform.QuartzCore.kCAMediaTimingFunctionLinear
import platform.darwin.NSObject

// Adapted from Telegram for macOS's LiquidGlassLensAnimation: a key path set at once, or sprung from where it is shown.
internal sealed interface LensAnimation {
    val duration: Double

    data object Immediate : LensAnimation {
        override val duration: Double = 0.0
    }

    data class Spring(
        override val duration: Double,
    ) : LensAnimation
}

@OptIn(ExperimentalForeignApi::class)
internal fun LensAnimation.update(
    layer: CALayer,
    key: String,
    value: Any?,
) {
    val current = layer.valueForKeyPath(key)
    if (current is NSObject && value != null && current.isEqual(value)) {
        if (this == LensAnimation.Immediate) layer.removeAnimationForKey(key)
        return
    }
    val existing = layer.animationForKey(key) as? CABasicAnimation
    val previous = if (existing != null) {
        layer.presentationLayer()?.valueForKeyPath(key) ?: existing.fromValue
    } else {
        current
    }
    layer.setValue(value, forKeyPath = key)
    layer.removeAnimationForKey(key)
    if (this !is LensAnimation.Spring || duration <= 0 || previous == null) return
    val spring = CASpringAnimation.animationWithKeyPath(key)
    spring.mass = SPRING_MASS
    spring.stiffness = SPRING_STIFFNESS
    spring.damping = SPRING_DAMPING
    spring.duration = SPRING_DURATION
    spring.speed = (SPRING_DURATION / duration).toFloat()
    spring.timingFunction = CAMediaTimingFunction.functionWithName(kCAMediaTimingFunctionLinear)
    spring.fromValue = previous
    spring.toValue = value
    layer.addAnimation(spring, forKey = key)
}

@OptIn(ExperimentalForeignApi::class)
internal fun LensAnimation.frame(
    layer: CALayer,
    frame: CValue<CGRect>,
    boundsOrigin: CValue<CGPoint> = CGPointMake(0.0, 0.0),
) {
    frame.useContents {
        update(layer, "position", NSValue.valueWithPoint(CGPointMake(origin.x, origin.y)))
        val originX = boundsOrigin.useContents { x }
        val originY = boundsOrigin.useContents { y }
        update(layer, "bounds", NSValue.valueWithRect(CGRectMake(originX, originY, size.width, size.height)))
    }
}

private const val SPRING_MASS = 3.0
private const val SPRING_STIFFNESS = 1000.0
private const val SPRING_DAMPING = 500.0
private const val SPRING_DURATION = 0.5
