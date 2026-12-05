@file:OptIn(ExperimentalFoundationStyleApi::class)

package com.xbot.kotogram.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.style.CustomStyle
import androidx.compose.foundation.style.ExperimentalFoundationStyleApi
import androidx.compose.foundation.style.NestedStyleKey
import androidx.compose.foundation.style.NestedStyleProviderStyleScope
import androidx.compose.foundation.style.Style
import androidx.compose.foundation.style.StyleResolver
import androidx.compose.foundation.style.StyleScope
import androidx.compose.foundation.style.border
import androidx.compose.foundation.style.checked
import androidx.compose.foundation.style.disabled
import androidx.compose.foundation.style.pressed
import androidx.compose.foundation.style.rememberUpdatedStyleState
import androidx.compose.foundation.style.size
import androidx.compose.foundation.style.styleAppearance
import androidx.compose.foundation.style.stylePropertyOf
import androidx.compose.foundation.style.styleResolver
import androidx.compose.foundation.style.toCommonStyle
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateMeasurement
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.PreviewKotogram
import com.xbot.kotogram.core.designsystem.PreviewKotogramLaptop
import com.xbot.kotogram.core.designsystem.style.laptop
import com.xbot.kotogram.core.designsystem.style.mediaQueryInfo
import com.xbot.kotogram.core.designsystem.style.rememberNestedStyleResolver
import com.xbot.kotogram.core.designsystem.style.rememberStyleResolvers
import com.xbot.kotogram.core.designsystem.style.styleable
import com.xbot.kotogram.core.designsystem.style.theme
import com.xbot.kotogram.core.designsystem.style.then
import kotlinx.coroutines.launch

@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: SwitchStyle = SwitchStyle,
) {
    with(LocalSwitchOverride.current) {
        SwitchOverrideScope(checked, onCheckedChange, modifier, enabled, style).Switch()
    }
}

internal interface SwitchOverride {
    @Composable
    fun SwitchOverrideScope.Switch()
}

internal class SwitchOverrideScope(
    val checked: Boolean,
    val onCheckedChange: ((Boolean) -> Unit)?,
    val modifier: Modifier,
    val enabled: Boolean,
    val style: SwitchStyle,
)

// Copied from Compose Material 3's Switch.kt (Apache-2.0), with a style resolved by foundation in place of its tokens.
internal object DefaultSwitchOverride : SwitchOverride {
    @Composable
    override fun SwitchOverrideScope.Switch() {
        val interactionSource = remember { MutableInteractionSource() }
        val state = rememberUpdatedStyleState(interactionSource) {
            it.isChecked = checked
            it.isEnabled = enabled
        }
        val resolvers = rememberStyleResolvers(SwitchStyle.Adaptive, style, ::SwitchStyleScopeImpl, state)
        val thumb = rememberNestedStyleResolver(ThumbStyleKey, state)
        val stateLayerSize = if (mediaQueryInfo().isLaptop) LaptopStateLayerSize else StateLayerSize
        val toggle = onCheckedChange?.let { onChange ->
            Modifier
                .minimumInteractiveComponentSize()
                .toggleable(
                    value = checked,
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    role = Role.Switch,
                    onValueChange = onChange,
                )
        } ?: Modifier
        Box(
            modifier
                .then(toggle)
                .wrapContentSize(Alignment.Center)
                .styleable(resolvers),
        ) {
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .then(ThumbElement(interactionSource, checked, resolvers.properties))
                    .indication(interactionSource, ripple(bounded = false, radius = stateLayerSize / 2))
                    .styleResolver(thumb)
                    .styleAppearance(thumb),
            )
        }
    }
}

private data class ThumbElement(
    val interactionSource: InteractionSource,
    val checked: Boolean,
    val resolver: StyleResolver,
) : ModifierNodeElement<ThumbNode>() {
    override fun create() = ThumbNode(interactionSource, checked, resolver)

    override fun update(node: ThumbNode) {
        node.interactionSource = interactionSource
        if (node.checked != checked || node.resolver !== resolver) node.invalidateMeasurement()
        node.checked = checked
        node.resolver = resolver
        node.update()
    }
}

private class ThumbNode(
    var interactionSource: InteractionSource,
    var checked: Boolean,
    var resolver: StyleResolver,
) : Modifier.Node(),
    LayoutModifierNode {
    override val shouldAutoInvalidate: Boolean get() = false

    private var isPressed = false
    private var offsetAnim: Animatable<Float, AnimationVector1D>? = null
    private var sizeAnim: Animatable<Float, AnimationVector1D>? = null
    private var initialOffset: Float = Float.NaN
    private var initialSize: Float = Float.NaN

    override fun onAttach() {
        coroutineScope.launch {
            var pressCount = 0
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> pressCount++
                    is PressInteraction.Release -> pressCount--
                    is PressInteraction.Cancel -> pressCount--
                }
                val pressed = pressCount > 0
                if (isPressed != pressed) {
                    isPressed = pressed
                    invalidateMeasurement()
                }
            }
        }
    }

    override fun onReset() {
        super.onReset()
        offsetAnim = null
        sizeAnim = null
        initialSize = Float.NaN
        initialOffset = Float.NaN
    }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult {
        var thumbSize = 0.dp
        var checkedThumbSize = 0.dp
        var outlineWidth = 0.dp
        resolver.resolve {
            thumbSize = ThumbSize.value
            checkedThumbSize = CheckedThumbSize.value
            outlineWidth = TrackOutlineWidth.value
        }
        val trackWidth = constraints.maxWidth.toDp()
        val trackHeight = constraints.maxHeight.toDp()
        val size = thumbSize.toPx()
        val actualSize = (sizeAnim?.value ?: size).toInt()
        val placeable = measurable.measure(Constraints.fixed(actualSize, actualSize))
        val minBound = ((trackHeight - size.toDp()) / 2f).toPx()
        val thumbPadding = (trackHeight - checkedThumbSize) / 2
        val maxBound = (trackWidth - checkedThumbSize - thumbPadding).toPx()
        val offset = when {
            isPressed && checked -> maxBound - outlineWidth.toPx()
            isPressed && !checked -> outlineWidth.toPx()
            checked -> maxBound
            else -> minBound
        }
        val spec = if (isPressed) snap() else ThumbAnimationSpec
        if (sizeAnim?.targetValue != size) {
            coroutineScope.launch { sizeAnim?.animateTo(size, spec) }
        }
        if (offsetAnim?.targetValue != offset) {
            coroutineScope.launch { offsetAnim?.animateTo(offset, spec) }
        }
        if (initialSize.isNaN() && initialOffset.isNaN()) {
            initialSize = size
            initialOffset = offset
        }
        return layout(actualSize, actualSize) {
            placeable.placeRelative(offsetAnim?.value?.toInt() ?: offset.toInt(), 0)
        }
    }

    fun update() {
        if (sizeAnim == null && !initialSize.isNaN()) sizeAnim = Animatable(initialSize)
        if (offsetAnim == null && !initialOffset.isNaN()) offsetAnim = Animatable(initialOffset)
    }
}

internal val LocalSwitchOverride: ProvidableCompositionLocal<SwitchOverride> =
    staticCompositionLocalOf { DefaultSwitchOverride }

@PreviewKotogram
@Composable
private fun SwitchPreview() {
    Row(
        modifier = Modifier.padding(KotogramTheme.spacing.large),
        horizontalArrangement = Arrangement.spacedBy(KotogramTheme.spacing.large),
    ) {
        Switch(checked = false, onCheckedChange = {})
        Switch(checked = true, onCheckedChange = {})
        Switch(checked = true, onCheckedChange = {}, enabled = false)
    }
}

@PreviewKotogramLaptop
@Composable
private fun SwitchLaptopPreview() = SwitchPreview()

@Suppress("MagicNumber")
fun interface SwitchStyle : CustomStyle<SwitchStyleScope> {
    companion object : SwitchStyle {
        override fun SwitchStyleScope.applyStyle() {}

        val Default = SwitchStyle {
            val colors = theme.colors
            size(52.dp, 32.dp)
            shape(CircleShape)
            background(colors.surfaceContainerHighest)
            border(2.dp, colors.outline)
            trackOutlineWidth(2.dp)
            thumbSize(16.dp)
            checkedThumbSize(24.dp)
            thumb {
                shape(CircleShape)
                background(colors.outline)
            }
            checked {
                background(colors.primary)
                borderColor(Color.Transparent)
                thumbSize(24.dp)
                thumb { background(colors.onPrimary) }
            }
            pressed { thumbSize(28.dp) }
            disabled {
                background(colors.surfaceContainerHighest.copy(alpha = 0.12f).compositeOver(colors.surface))
                borderColor(colors.onSurface.copy(alpha = 0.12f).compositeOver(colors.surface))
                thumb { background(colors.onSurface.copy(alpha = 0.38f).compositeOver(colors.surface)) }
                checked {
                    background(colors.onSurface.copy(alpha = 0.12f).compositeOver(colors.surface))
                    borderColor(Color.Transparent)
                    thumb { background(colors.surface) }
                }
            }
        }

        val Adaptive = Default then SwitchStyle {
            laptop {
                size(34.dp, 20.dp)
                borderWidth(1.5.dp)
                trackOutlineWidth(1.5.dp)
                thumbSize(10.dp)
                checkedThumbSize(16.dp)
                checked { thumbSize(16.dp) }
                pressed { thumbSize(17.dp) }
            }
        }
    }
}

interface SwitchStyleScope :
    StyleScope,
    NestedStyleProviderStyleScope {
    fun thumbSize(value: Dp) = ThumbSize.provide(value)

    fun checkedThumbSize(value: Dp) = CheckedThumbSize.provide(value)

    fun trackOutlineWidth(value: Dp) = TrackOutlineWidth.provide(value)

    fun thumb(style: Style) = provideNestedStyle(ThumbStyleKey, style.toCommonStyle())
}

private class SwitchStyleScopeImpl(
    style: StyleScope,
    nested: NestedStyleProviderStyleScope,
) : StyleScope by style,
    NestedStyleProviderStyleScope by nested,
    SwitchStyleScope

private val ThumbSize = stylePropertyOf("Switch.ThumbSize", ::lerp) { 0.dp }
private val CheckedThumbSize = stylePropertyOf("Switch.CheckedThumbSize", ::lerp) { 0.dp }
private val TrackOutlineWidth = stylePropertyOf("Switch.TrackOutlineWidth", ::lerp) { 0.dp }
private val ThumbStyleKey = NestedStyleKey("Switch.Thumb")
private val StateLayerSize = 40.dp
private val LaptopStateLayerSize = 28.dp
private val ThumbAnimationSpec: AnimationSpec<Float> = spring(dampingRatio = 0.9f, stiffness = 1400f)
