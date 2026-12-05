@file:OptIn(ExperimentalFoundationStyleApi::class)

package com.xbot.kotogram.core.designsystem.component

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.style.CustomStyle
import androidx.compose.foundation.style.ExperimentalFoundationStyleApi
import androidx.compose.foundation.style.StyleResolver
import androidx.compose.foundation.style.StyleScope
import androidx.compose.foundation.style.checked
import androidx.compose.foundation.style.disabled
import androidx.compose.foundation.style.rememberUpdatedStyleState
import androidx.compose.foundation.style.size
import androidx.compose.foundation.style.stylePropertyOf
import androidx.compose.foundation.style.styleable
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.State
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.PreviewKotogram
import com.xbot.kotogram.core.designsystem.PreviewKotogramLaptop
import com.xbot.kotogram.core.designsystem.extensions.cross
import com.xbot.kotogram.core.designsystem.extensions.degrees
import com.xbot.kotogram.core.designsystem.extensions.dot
import com.xbot.kotogram.core.designsystem.extensions.lineTo
import com.xbot.kotogram.core.designsystem.extensions.moveTo
import com.xbot.kotogram.core.designsystem.extensions.normalized
import com.xbot.kotogram.core.designsystem.style.laptop
import com.xbot.kotogram.core.designsystem.style.mediaQueryInfo
import com.xbot.kotogram.core.designsystem.style.rememberStyleResolver
import com.xbot.kotogram.core.designsystem.style.theme
import com.xbot.kotogram.core.designsystem.style.then
import com.xbot.kotogram.core.designsystem.theme.currentPlatform

@Composable
fun Checkbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: CheckboxStyle = CheckboxStyle,
) {
    with(LocalCheckboxOverride.current) {
        CheckboxOverrideScope(checked, onCheckedChange, modifier, enabled, style).Checkbox()
    }
}

internal interface CheckboxOverride {
    @Composable
    fun CheckboxOverrideScope.Checkbox()
}

internal class CheckboxOverrideScope(
    val checked: Boolean,
    val onCheckedChange: ((Boolean) -> Unit)?,
    val modifier: Modifier,
    val enabled: Boolean,
    val style: CheckboxStyle,
)

// Adapted from Material Components for Android's checkbox drawables (mtrl_checkbox_button_*, Apache-2.0).
internal object DefaultCheckboxOverride : CheckboxOverride {
    @Composable
    override fun CheckboxOverrideScope.Checkbox() {
        val transition = updateTransition(checked)
        val motion = transition.animateCheckbox()
        val holdsCheckedColor = transition.currentState || transition.targetState
        val state = rememberUpdatedStyleState(null) {
            it.isChecked = holdsCheckedColor
            it.isEnabled = enabled
        }
        val resolver = rememberStyleResolver(CheckboxStyle.Adaptive, style, ::CheckboxStyleScopeImpl, state)
        val stateLayerSize = if (mediaQueryInfo().isLaptop) LaptopStateLayerSize else StateLayerSize
        val toggle = onCheckedChange?.let { onChange ->
            Modifier
                .minimumInteractiveComponentSize()
                .toggleable(
                    value = checked,
                    interactionSource = null,
                    indication = ripple(bounded = false, radius = stateLayerSize / 2),
                    enabled = enabled,
                    role = Role.Checkbox,
                    onValueChange = onChange,
                )
        } ?: Modifier
        Spacer(
            modifier
                .then(toggle)
                .wrapContentSize(Alignment.Center)
                .styleable(resolver)
                .drawCheckbox(resolver, motion, checked),
        )
    }
}

private class CheckboxMotion(
    val zoom: State<Float>,
    val boxAlpha: State<Float>,
    val checkAlpha: State<Float>,
    val checkTrim: State<Float>,
)

@Composable
private fun Transition<Boolean>.animateCheckbox() = CheckboxMotion(
    zoom = animateFloat({ if (targetState) EnterSpec else ExitSpec }) { if (it) 1f else COLLAPSED_SCALE },
    boxAlpha = animateFloat({ FadeSpec }) { if (it) 1f else 0f },
    checkAlpha = animateFloat({ if (targetState) snap() else FadeSpec }) { if (it) 1f else 0f },
    checkTrim = animateFloat({ if (targetState) EnterSpec else snap() }) { if (it) 1f else 0f },
)

private fun Modifier.drawCheckbox(
    resolver: StyleResolver,
    motion: CheckboxMotion,
    checked: Boolean,
): Modifier = drawWithCache {
    val shape = resolver.resolve { BoxShape.value }
    val box = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
    // Hack: clipped to the shape, a stroke of twice the border is the shape's inset ring.
    val ring = Stroke(resolver.resolve { BoxBorderWidth.value }.toPx() * 2)
    val check = PathMeasure().apply { setPath(checkmarkOutline(resolver), false) }
    val drawn = Path()
    val layer = Paint()
    onDrawBehind {
        val boxColor = resolver.resolve { BoxColor.value }
        val checkmarkColor = resolver.resolve { CheckmarkColor.value }
        drawTinted(boxColor, layer) { color ->
            if (ring.width > 0f) clipPath(box) { drawPath(box, color, style = ring) }
            scale(motion.zoom.value) { drawPath(box, color, alpha = motion.boxAlpha.value) }
        }
        val trim = if (checked) motion.checkTrim.value else 1f
        if (trim > 0f && motion.checkAlpha.value > 0f) {
            drawn.rewind()
            check.getSegment(0f, check.length * trim, drawn, true)
            scale(motion.zoom.value) { drawPath(drawn, checkmarkColor, alpha = motion.checkAlpha.value) }
        }
    }
}

internal val LocalCheckboxOverride: ProvidableCompositionLocal<CheckboxOverride> =
    staticCompositionLocalOf { DefaultCheckboxOverride }

// Workaround: translucent paths that overlap darken each other, so they are drawn opaque into one translucent layer.
private inline fun DrawScope.drawTinted(
    color: Color,
    layer: Paint,
    draw: DrawScope.(Color) -> Unit,
) {
    if (color.alpha >= 1f) {
        draw(color)
        return
    }
    drawIntoCanvas { canvas ->
        layer.alpha = color.alpha
        canvas.saveLayer(Rect(Offset.Zero, size), layer)
        draw(color.copy(alpha = 1f))
        canvas.restore()
    }
}

// Hack: the outline starts at the check's inner corner, as the view's path does, so trimming it draws the check in.
private fun CacheDrawScope.checkmarkOutline(resolver: StyleResolver): Path {
    val checkStart = resolver.resolve { CheckStart.value }
    val checkCorner = resolver.resolve { CheckCorner.value }
    val checkEnd = resolver.resolve { CheckEnd.value }
    val start = Offset(size.width * checkStart.x, size.height * checkStart.y)
    val corner = Offset(size.width * checkCorner.x, size.height * checkCorner.y)
    val end = Offset(size.width * checkEnd.x, size.height * checkEnd.y)
    val half = resolver.resolve { CheckWidth.value }.toPx() / 2
    val toCorner = (corner - start).normalized()
    val toEnd = (end - corner).normalized()
    val turn = if (toCorner cross toEnd < 0f) 1f else -1f
    val inner1 = Offset(toCorner.y, -toCorner.x) * turn
    val inner2 = Offset(toEnd.y, -toEnd.x) * turn
    val miter = (inner1 + inner2) * (half / (1f + (inner1 dot inner2)))
    val bend = Offset(inner1 dot inner2, inner1 cross inner2).degrees()
    val round = resolver.resolve { CheckCap.value } == StrokeCap.Round
    return Path().apply {
        moveTo(corner + miter)
        lineTo(start + inner1 * half)
        if (round) arcTo(Rect(start, half), inner1.degrees(), -HALF_TURN * turn, false)
        lineTo(start - inner1 * half)
        if (round) {
            lineTo(corner - inner1 * half)
            arcTo(Rect(corner, half), (-inner1).degrees(), bend, false)
        } else {
            lineTo(corner - miter)
        }
        lineTo(end - inner2 * half)
        if (round) arcTo(Rect(end, half), (-inner2).degrees(), -HALF_TURN * turn, false)
        lineTo(end + inner2 * half)
        close()
    }
}

@PreviewKotogram
@Composable
private fun CheckboxPreview() {
    Row(
        modifier = Modifier.padding(KotogramTheme.spacing.large),
        horizontalArrangement = Arrangement.spacedBy(KotogramTheme.spacing.large),
    ) {
        Checkbox(checked = false, onCheckedChange = {})
        Checkbox(checked = true, onCheckedChange = {})
        Checkbox(checked = true, onCheckedChange = {}, enabled = false)
    }
}

@PreviewKotogramLaptop
@Composable
private fun CheckboxLaptopPreview() = CheckboxPreview()

private const val HALF_TURN = 180f

@Suppress("MagicNumber")
private val EmphasizedDecelerate = CubicBezierEasing(0.1f, 0.7f, 0.1f, 1f)

@Suppress("MagicNumber")
private val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.2f)

@Suppress("MagicNumber")
fun interface CheckboxStyle : CustomStyle<CheckboxStyleScope> {
    companion object : CheckboxStyle {
        override fun CheckboxStyleScope.applyStyle() {}

        val Default = CheckboxStyle {
            val apple = currentPlatform.isApple
            size(if (apple) 22.dp else 18.dp)
            boxShape(if (apple) CircleShape else RoundedCornerShape(2.dp))
            boxBorderWidth(if (apple) 1.5.dp else 2.dp)
            checkWidth(if (apple) 1.8.dp else 2.dp)
            checkCap(if (apple) StrokeCap.Round else StrokeCap.Butt)
            if (apple) {
                checkmark(Offset(0.27f, 0.52f), Offset(0.43f, 0.68f), Offset(0.74f, 0.36f))
            } else {
                checkmark(Offset(3.7f / 18, 9.3f / 18), Offset(7f / 18, 12.6f / 18), Offset(14.3f / 18, 5.3f / 18))
            }
            boxColor(theme.colors.onSurfaceVariant)
            checkmarkColor(theme.colors.onPrimary)
            checked { boxColor(theme.colors.primary) }
            disabled {
                boxColor(theme.colors.onSurfaceVariant.copy(alpha = 0.38f))
                checkmarkColor(theme.colors.surface)
                checked { boxColor(theme.colors.onSurface.copy(alpha = 0.38f)) }
            }
        }

        val Adaptive = Default then CheckboxStyle {
            laptop {
                size(14.dp)
                boxShape(RoundedCornerShape(3.dp))
                boxBorderWidth(1.dp)
                checkWidth(1.5.dp)
            }
        }
    }
}

interface CheckboxStyleScope : StyleScope {
    fun boxShape(value: Shape) = BoxShape.provide(value)

    fun boxBorderWidth(value: Dp) = BoxBorderWidth.provide(value)

    fun boxColor(value: Color) = BoxColor.provide(value)

    fun checkWidth(value: Dp) = CheckWidth.provide(value)

    fun checkCap(value: StrokeCap) = CheckCap.provide(value)

    fun checkmarkColor(value: Color) = CheckmarkColor.provide(value)

    fun checkmark(
        start: Offset,
        corner: Offset,
        end: Offset,
    ) {
        CheckStart.provide(start)
        CheckCorner.provide(corner)
        CheckEnd.provide(end)
    }
}

private class CheckboxStyleScopeImpl(
    style: StyleScope,
) : StyleScope by style,
    CheckboxStyleScope

private val BoxShape = stylePropertyOf<Shape>("Checkbox.BoxShape") { RectangleShape }
private val BoxBorderWidth = stylePropertyOf("Checkbox.BoxBorderWidth", ::lerp) { 0.dp }
private val BoxColor = stylePropertyOf("Checkbox.BoxColor", ::lerp) { Color.Unspecified }
private val CheckWidth = stylePropertyOf("Checkbox.CheckWidth", ::lerp) { 0.dp }
private val CheckCap = stylePropertyOf("Checkbox.CheckCap") { StrokeCap.Butt }
private val CheckmarkColor = stylePropertyOf("Checkbox.CheckmarkColor", ::lerp) { Color.Unspecified }
private val CheckStart = stylePropertyOf("Checkbox.CheckStart", ::lerp) { Offset.Zero }
private val CheckCorner = stylePropertyOf("Checkbox.CheckCorner", ::lerp) { Offset.Zero }
private val CheckEnd = stylePropertyOf("Checkbox.CheckEnd", ::lerp) { Offset.Zero }
private val StateLayerSize = 40.dp
private val LaptopStateLayerSize = 28.dp
private const val COLLAPSED_SCALE = 0.6f
private val EnterSpec = tween<Float>(durationMillis = 350, easing = EmphasizedDecelerate)
private val ExitSpec = tween<Float>(durationMillis = 150, easing = EmphasizedAccelerate)
private val FadeSpec = tween<Float>(durationMillis = 50, easing = LinearEasing)
