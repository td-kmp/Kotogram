@file:OptIn(androidx.compose.foundation.style.ExperimentalFoundationStyleApi::class)

package com.xbot.kotogram.core.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.repeatable
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.style.CustomStyle
import androidx.compose.foundation.style.NestedStyleKey
import androidx.compose.foundation.style.NestedStyleProviderStyleScope
import androidx.compose.foundation.style.Style
import androidx.compose.foundation.style.StyleResolver
import androidx.compose.foundation.style.StyleScope
import androidx.compose.foundation.style.StyleState
import androidx.compose.foundation.style.StyleStateKey
import androidx.compose.foundation.style.animate
import androidx.compose.foundation.style.border
import androidx.compose.foundation.style.contentColor
import androidx.compose.foundation.style.disabled
import androidx.compose.foundation.style.rememberUpdatedStyleState
import androidx.compose.foundation.style.state
import androidx.compose.foundation.style.stylePropertyOf
import androidx.compose.foundation.style.styleable
import androidx.compose.foundation.style.toCommonStyle
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.placeCursorAtEnd
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.PreviewKotogram
import com.xbot.kotogram.core.designsystem.PreviewKotogramLaptop
import com.xbot.kotogram.core.designsystem.component.platform.OneTimeCodeImeOptions
import com.xbot.kotogram.core.designsystem.style.laptop
import com.xbot.kotogram.core.designsystem.style.rememberNestedStyleResolver
import com.xbot.kotogram.core.designsystem.style.rememberStyleResolvers
import com.xbot.kotogram.core.designsystem.style.styleResolvers
import com.xbot.kotogram.core.designsystem.style.theme
import com.xbot.kotogram.core.designsystem.style.then
import kotlin.math.roundToInt

@Composable
fun CodeField(
    state: TextFieldState,
    length: Int,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false,
    supportingText: @Composable (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = CodeFieldKeyboardOptions,
    onKeyboardAction: KeyboardActionHandler? = null,
    style: CodeFieldStyle = CodeFieldStyle,
    interactionSource: MutableInteractionSource? = null,
) {
    @Suppress("NAME_SHADOWING")
    val interactionSource = interactionSource ?: remember { MutableInteractionSource() }
    val inputTransformation = remember(length) { CodeInputTransformation(length) }

    // Workaround: the style's node starts listening after the first frame, and a focus requested earlier would be lost.
    val focused by interactionSource.collectIsFocusedAsState()
    val fieldState = rememberUpdatedStyleState(null) {
        it.isEnabled = enabled
        it.isFocused = focused
        it[FieldError] = isError
    }
    val resolvers = rememberStyleResolvers(CodeFieldStyle.Adaptive, style, ::CodeFieldStyleScopeImpl, fieldState)
    val texts = rememberCodeTexts()
    val shake = remember { Animatable(0f) }
    LaunchedEffect(isError) {
        if (isError) shake.shake()
    }
    LaunchedEffect(state) {
        snapshotFlow { state.selection == TextRange(state.text.length) }.collect { atEnd ->
            if (!atEnd) state.edit { placeCursorAtEnd() }
        }
    }
    CompositionLocalProvider(LocalTextSelectionColors provides HiddenSelectionColors) {
        BasicTextField(
            state = state,
            modifier = modifier.semantics { contentType = ContentType.SmsOtpCode }.styleResolvers(resolvers),
            enabled = enabled,
            inputTransformation = inputTransformation,
            textStyle = texts.digit,
            keyboardOptions = keyboardOptions,
            onKeyboardAction = onKeyboardAction,
            lineLimits = TextFieldLineLimits.SingleLine,
            interactionSource = interactionSource,
            cursorBrush = SolidColor(Color.Transparent),
            decorator = TextFieldDecorator { innerTextField ->
                CodeFieldDecoration(
                    innerTextField = innerTextField,
                    text = state.text,
                    length = length,
                    enabled = enabled,
                    isError = isError,
                    supportingText = supportingText,
                    shakeOffset = { shake.value },
                    focused = focused,
                    style = resolvers.properties,
                    fieldState = fieldState,
                    texts = texts,
                )
            },
        )
    }
}

@Composable
private fun CodeFieldDecoration(
    innerTextField: @Composable () -> Unit,
    text: CharSequence,
    length: Int,
    enabled: Boolean,
    isError: Boolean,
    supportingText: @Composable (() -> Unit)?,
    shakeOffset: () -> Float,
    focused: Boolean,
    style: StyleResolver,
    fieldState: StyleState,
    texts: CodeTexts,
) {
    val activeIndex = minOf(text.length, length - 1)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier.offset { IntOffset(shakeOffset().dp.roundToPx(), 0) },
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.matchParentSize().alpha(0f)) { innerTextField() }
            CodeCells(length, text, activeIndex, focused, enabled, isError, style, texts)
        }
        AnimatedContent(
            targetState = supportingText,
            transitionSpec = { fadeIn(tween(DIGIT_MILLIS)) togetherWith fadeOut(tween(DIGIT_MILLIS)) },
            contentKey = { it != null },
            label = "CodeFieldSupportingText",
        ) { content ->
            if (content != null) {
                val resolver = rememberNestedStyleResolver(CodeSupportingKey, fieldState)
                Box(Modifier.styleable(resolver)) { ProvideTextStyle(texts.supporting, content) }
            }
        }
    }
}

@Composable
private fun CodeCells(
    length: Int,
    text: CharSequence,
    activeIndex: Int,
    focused: Boolean,
    enabled: Boolean,
    isError: Boolean,
    style: StyleResolver,
    texts: CodeTexts,
) {
    Layout(
        content = {
            repeat(length) { index ->
                CodeCell(
                    digit = text.getOrNull(index),
                    active = focused && enabled && index == activeIndex,
                    enabled = enabled,
                    isError = isError,
                    texts = texts,
                )
            }
        },
        measurePolicy = remember(style, texts) { CodeCellsMeasurePolicy(style, texts.digit.fontSize) },
    )
}

@Composable
private fun CodeCell(
    digit: Char?,
    active: Boolean,
    enabled: Boolean,
    isError: Boolean,
    texts: CodeTexts,
) {
    val cellState = rememberUpdatedStyleState(null) {
        it.isEnabled = enabled
        it[CellActive] = active
        it[FieldError] = isError
    }
    val resolver = rememberNestedStyleResolver(CellKey, cellState)
    val onSurface = KotogramTheme.colors.onSurface
    val textColor = if (enabled) onSurface else onSurface.copy(alpha = DISABLED_ALPHA)
    val rise = with(LocalDensity.current) { DigitRise.roundToPx() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .styleable(resolver),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = digit,
            transitionSpec = {
                val digitSpec = tween<Float>(DIGIT_MILLIS, easing = EaseOut)
                (
                    fadeIn(digitSpec) +
                        slideInVertically(tween(DIGIT_MILLIS, easing = EaseOut)) { rise } +
                        scaleIn(DigitSpring, initialScale = DIGIT_SCALE)
                    ) togetherWith (
                    fadeOut(digitSpec) + scaleOut(digitSpec, DIGIT_SCALE)
                    ) using SizeTransform(clip = false)
            },
            contentAlignment = Alignment.Center,
            label = "CodeDigit",
        ) { shown ->
            if (shown != null) {
                BasicText(
                    text = shown.toString(),
                    style = texts.digit.copy(color = textColor),
                    softWrap = false,
                    maxLines = 1,
                )
            }
        }
    }
}

private class CodeCellsMeasurePolicy(
    private val style: StyleResolver,
    private val fontSize: TextUnit,
) : MeasurePolicy {
    override fun MeasureScope.measure(
        measurables: List<Measurable>,
        constraints: Constraints,
    ): MeasureResult {
        val count = measurables.size
        val gap = style.resolve { CellSpacing.value }.roundToPx()
        val cellSize = style.resolve { CellSize.value }
        val fontScale = if (fontSize.isSp) {
            maxOf(
                1f,
                fontSize.toPx() / fontSize.value.dp.toPx(),
            )
        } else {
            1f
        }
        val cellWidth = (cellSize.width.toPx() * fontScale).roundToInt()
        val height = (cellSize.height.toPx() * fontScale).roundToInt()
        val gaps = gap * (count - 1).coerceAtLeast(0)
        val fitting = if (constraints.hasBoundedWidth &&
            count > 0
        ) {
            (constraints.maxWidth - gaps) / count
        } else {
            cellWidth
        }
        val width = minOf(cellWidth, fitting).coerceAtLeast(0)
        val cells = measurables.map { it.measure(Constraints.fixed(width, height)) }
        return layout(width * count + gaps, height) {
            cells.forEachIndexed { index, cell -> cell.placeRelative(index * (width + gap), 0) }
        }
    }
}

private class CodeInputTransformation(
    private val codeLength: Int,
) : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        val digits = asCharSequence().filter(Char::isDigit)
        when {
            digits.length <= codeLength -> if (!digits.contentEquals(
                    asCharSequence(),
                )
            ) {
                replace(0, length, digits)
            }

            else -> {
                val inserted = insertedDigits()
                if (inserted.length >=
                    codeLength
                ) {
                    replace(0, length, inserted.take(codeLength))
                } else {
                    revertAllChanges()
                }
            }
        }
        placeCursorAtEnd()
    }

    private fun TextFieldBuffer.insertedDigits(): String {
        val current = asCharSequence()
        val inserted = if (current.startsWith(originalText)) {
            current.subSequence(originalText.length, current.length)
        } else {
            current
        }
        return inserted.filter(Char::isDigit).toString()
    }
}

private suspend fun Animatable<Float, *>.shake() {
    snapTo(-SHAKE_DISTANCE)
    animateTo(
        targetValue = SHAKE_DISTANCE,
        animationSpec = repeatable(
            iterations = SHAKE_LEGS,
            animation = tween(SHAKE_LEG_MILLIS, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
    )
    snapTo(0f)
}

private val HiddenSelectionColors = TextSelectionColors(
    handleColor = Color.Transparent,
    backgroundColor = Color.Transparent,
)

private val CodeFieldKeyboardOptions = KeyboardOptions(
    keyboardType = KeyboardType.NumberPassword,
    imeAction = ImeAction.Done,
    autoCorrectEnabled = false,
    platformImeOptions = OneTimeCodeImeOptions,
)

@PreviewKotogram
@Composable
private fun CodeFieldPreview() {
    Column(
        modifier = Modifier.padding(KotogramTheme.spacing.large),
        verticalArrangement = Arrangement.spacedBy(KotogramTheme.spacing.large),
    ) {
        CodeField(state = rememberTextFieldState("123"), length = 5)
        CodeField(state = rememberTextFieldState("123456"), length = 6)
        CodeField(state = rememberTextFieldState("12345"), length = 5, enabled = false)
    }
}

@PreviewKotogramLaptop
@Composable
private fun CodeFieldLaptopPreview() = CodeFieldPreview()

@Immutable
private class CodeTexts(
    val digit: TextStyle,
    val supporting: TextStyle,
)

@Composable
private fun rememberCodeTexts(): CodeTexts {
    val typography = KotogramTheme.typography
    return remember(typography) {
        CodeTexts(
            digit = typography.headlineMedium.merge(fontFeatureSettings = "tnum"),
            supporting = typography.bodySmall.merge(textAlign = TextAlign.Center),
        )
    }
}

@Suppress("MagicNumber")
fun interface CodeFieldStyle : CustomStyle<CodeFieldStyleScope> {
    companion object : CodeFieldStyle {
        override fun CodeFieldStyleScope.applyStyle() {}

        val Default = CodeFieldStyle {
            val colors = theme.colors
            cellSize(DpSize(43.dp, 51.dp))
            cellSpacing(15.dp)
            cell {
                shape(RoundedCornerShape(15.dp))
                background(colors.surfaceContainerHighest)
                border(1.dp, Color.Transparent)
                animate(tween(200)) {
                    state(CellActive) {
                        borderColor(colors.primary)
                        state(FieldError) { borderColor(colors.error) }
                    }
                }
            }
            supporting {
                contentPaddingTop(theme.spacing.small)
                animate(tween(200)) {
                    contentColor(colors.onSurfaceVariant)
                    state(FieldError) { contentColor(colors.error) }
                    disabled { contentColor(colors.onSurface.copy(alpha = DISABLED_ALPHA)) }
                }
            }
        }

        val Adaptive = Default then CodeFieldStyle {
            laptop {
                cellSize(DpSize(40.dp, 40.dp))
                cellSpacing(8.dp)
                cell { shape(theme.shapes.medium) }
            }
        }
    }
}

interface CodeFieldStyleScope :
    StyleScope,
    NestedStyleProviderStyleScope {
    fun cellSize(value: DpSize) = CellSize.provide(value)

    fun cellSpacing(value: Dp) = CellSpacing.provide(value)

    fun cell(style: Style) = provideNestedStyle(CellKey, style.toCommonStyle())

    fun supporting(style: Style) = provideNestedStyle(CodeSupportingKey, style.toCommonStyle())
}

private class CodeFieldStyleScopeImpl(
    style: StyleScope,
    nested: NestedStyleProviderStyleScope,
) : StyleScope by style,
    NestedStyleProviderStyleScope by nested,
    CodeFieldStyleScope

private val CellActive = StyleStateKey(false)
private val CellKey = NestedStyleKey("CodeField.Cell")
private val CodeSupportingKey = NestedStyleKey("CodeField.Supporting")
private val CellSize = stylePropertyOf("CodeField.CellSize", ::lerp) { DpSize.Zero }
private val CellSpacing = stylePropertyOf("CodeField.CellSpacing", ::lerp) { 0.dp }
private val DigitRise = 5.dp
private const val DIGIT_SCALE = 0.1f
private const val DIGIT_MILLIS = 200
private val DigitSpring = spring<Float>(dampingRatio = 0.656f, stiffness = 180f)
private const val SHAKE_DISTANCE = 3f
private const val SHAKE_LEGS = 8
private const val SHAKE_LEG_MILLIS = 40
private const val DISABLED_ALPHA = 0.38f
