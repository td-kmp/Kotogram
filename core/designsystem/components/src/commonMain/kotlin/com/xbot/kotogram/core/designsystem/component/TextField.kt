@file:Suppress("TooManyFunctions")
@file:OptIn(ExperimentalFoundationStyleApi::class)

package com.xbot.kotogram.core.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.style.CustomStyle
import androidx.compose.foundation.style.ExperimentalFoundationStyleApi
import androidx.compose.foundation.style.NestedStyleKey
import androidx.compose.foundation.style.NestedStyleProviderStyleScope
import androidx.compose.foundation.style.Style
import androidx.compose.foundation.style.StyleResolver
import androidx.compose.foundation.style.StyleScope
import androidx.compose.foundation.style.StyleState
import androidx.compose.foundation.style.StyleStateKey
import androidx.compose.foundation.style.animate
import androidx.compose.foundation.style.contentColor
import androidx.compose.foundation.style.contentPadding
import androidx.compose.foundation.style.disabled
import androidx.compose.foundation.style.focused
import androidx.compose.foundation.style.rememberUpdatedStyleState
import androidx.compose.foundation.style.size
import androidx.compose.foundation.style.state
import androidx.compose.foundation.style.stylePlacement
import androidx.compose.foundation.style.stylePropertyOf
import androidx.compose.foundation.style.styleable
import androidx.compose.foundation.style.toCommonStyle
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.sp
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.PreviewKotogram
import com.xbot.kotogram.core.designsystem.PreviewKotogramLaptop
import com.xbot.kotogram.core.designsystem.style.StyleResolvers
import com.xbot.kotogram.core.designsystem.style.laptop
import com.xbot.kotogram.core.designsystem.style.mediaQueryInfo
import com.xbot.kotogram.core.designsystem.style.rememberNestedStyleResolver
import com.xbot.kotogram.core.designsystem.style.rememberStyleResolvers
import com.xbot.kotogram.core.designsystem.style.styleResolvers
import com.xbot.kotogram.core.designsystem.style.theme
import com.xbot.kotogram.core.designsystem.style.then

@Composable
fun TextField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    title: @Composable (() -> Unit)? = null,
    suggestion: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    mask: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    prefix: @Composable (() -> Unit)? = null,
    suffix: @Composable (() -> Unit)? = null,
    supportingText: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    inputTransformation: InputTransformation? = null,
    outputTransformation: OutputTransformation? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.Default,
    onTextLayout: (Density.(getResult: () -> TextLayoutResult?) -> Unit)? = null,
    scrollState: ScrollState = rememberScrollState(),
    style: TextFieldStyle = TextFieldStyle,
    interactionSource: MutableInteractionSource? = null,
) {
    @Suppress("NAME_SHADOWING")
    val interactionSource = interactionSource ?: remember { MutableInteractionSource() }
    TextField(
        state = state,
        field = rememberFieldStyle(
            TextFieldStyle.Adaptive,
            style,
            ::TextFieldStyleScopeImpl,
            enabled,
            isError,
            interactionSource,
        ),
        texts = rememberTextFieldTexts(),
        modifier = modifier,
        enabled = enabled,
        readOnly = readOnly,
        title = title,
        suggestion = suggestion,
        placeholder = placeholder,
        mask = mask,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        prefix = prefix,
        suffix = suffix,
        supportingText = supportingText,
        isError = isError,
        inputTransformation = inputTransformation,
        outputTransformation = outputTransformation,
        keyboardOptions = keyboardOptions,
        onKeyboardAction = onKeyboardAction,
        lineLimits = lineLimits,
        onTextLayout = onTextLayout,
        scrollState = scrollState,
        interactionSource = interactionSource,
    )
}

@Suppress("LongParameterList")
@Composable
internal fun TextField(
    state: TextFieldState,
    field: FieldStyle,
    texts: TextFieldTexts,
    interactionSource: MutableInteractionSource,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    title: @Composable (() -> Unit)? = null,
    suggestion: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    mask: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    prefix: @Composable (() -> Unit)? = null,
    suffix: @Composable (() -> Unit)? = null,
    supportingText: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    inputTransformation: InputTransformation? = null,
    outputTransformation: OutputTransformation? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.Default,
    onTextLayout: (Density.(getResult: () -> TextLayoutResult?) -> Unit)? = null,
    scrollState: ScrollState = rememberScrollState(),
) {
    BasicTextField(
        state = state,
        modifier = modifier.styleResolvers(field.resolvers).stylePlacement(field.resolvers.properties),
        enabled = enabled,
        readOnly = readOnly,
        inputTransformation = inputTransformation,
        textStyle = inputTextStyle(texts.text, enabled),
        keyboardOptions = keyboardOptions,
        onKeyboardAction = onKeyboardAction,
        lineLimits = lineLimits,
        onTextLayout = onTextLayout,
        interactionSource = interactionSource,
        cursorBrush = SolidColor(cursorColor(isError)),
        outputTransformation = outputTransformation,
        decorator = TextFieldDecorator { innerTextField ->
            TextFieldDecoration(
                innerTextField = innerTextField,
                isEmpty = state.text.isEmpty(),
                field = field,
                texts = texts,
                title = title,
                suggestion = suggestion,
                placeholder = placeholder,
                mask = mask,
                leadingIcon = leadingIcon,
                trailingIcon = trailingIcon,
                prefix = prefix,
                suffix = suffix,
                supportingText = supportingText,
            )
        },
        scrollState = scrollState,
    )
}

@Composable
fun SecureTextField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    title: @Composable (() -> Unit)? = null,
    suggestion: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    prefix: @Composable (() -> Unit)? = null,
    suffix: @Composable (() -> Unit)? = null,
    supportingText: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    inputTransformation: InputTransformation? = null,
    textObfuscationMode: TextObfuscationMode = TextObfuscationMode.RevealLastTyped,
    textObfuscationCharacter: Char = DEFAULT_OBFUSCATION_CHARACTER,
    keyboardOptions: KeyboardOptions = SecureTextFieldKeyboardOptions,
    onKeyboardAction: KeyboardActionHandler? = null,
    onTextLayout: (Density.(getResult: () -> TextLayoutResult?) -> Unit)? = null,
    style: TextFieldStyle = TextFieldStyle,
    interactionSource: MutableInteractionSource? = null,
) {
    @Suppress("NAME_SHADOWING")
    val interactionSource = interactionSource ?: remember { MutableInteractionSource() }
    val field =
        rememberFieldStyle(
            TextFieldStyle.Adaptive,
            style,
            ::TextFieldStyleScopeImpl,
            enabled,
            isError,
            interactionSource,
        )
    val texts = rememberTextFieldTexts()
    BasicSecureTextField(
        state = state,
        modifier = modifier.styleResolvers(field.resolvers).stylePlacement(field.resolvers.properties),
        enabled = enabled,
        inputTransformation = inputTransformation,
        textStyle = inputTextStyle(texts.text, enabled),
        keyboardOptions = keyboardOptions,
        onKeyboardAction = onKeyboardAction,
        onTextLayout = onTextLayout,
        interactionSource = interactionSource,
        cursorBrush = SolidColor(cursorColor(isError)),
        decorator = TextFieldDecorator { innerTextField ->
            TextFieldDecoration(
                innerTextField = innerTextField,
                isEmpty = state.text.isEmpty(),
                field = field,
                texts = texts,
                title = title,
                suggestion = suggestion,
                placeholder = placeholder,
                mask = null,
                leadingIcon = leadingIcon,
                trailingIcon = trailingIcon,
                prefix = prefix,
                suffix = suffix,
                supportingText = supportingText,
            )
        },
        textObfuscationMode = textObfuscationMode,
        textObfuscationCharacter = textObfuscationCharacter,
    )
}

@Immutable
internal class TextFieldTexts(
    val text: TextStyle,
    val placeholder: TextStyle,
    val title: TextStyle,
    val suggestion: TextStyle,
    val supporting: TextStyle,
)

@Composable
internal fun rememberTextFieldTexts(): TextFieldTexts {
    val typography = KotogramTheme.typography
    val laptop = mediaQueryInfo().isLaptop
    return remember(typography, laptop) {
        TextFieldTexts(
            text = typography.bodyLarge,
            placeholder = if (laptop) typography.bodyMedium else typography.bodyLarge,
            title = if (laptop) typography.bodySmall else typography.bodyMedium,
            suggestion = typography.bodyMedium,
            supporting = typography.bodyMedium,
        )
    }
}

@Stable
internal class FieldStyle(
    val resolvers: StyleResolvers,
    val state: StyleState,
)

@Composable
internal fun <S : TextFieldStyleScope> rememberFieldStyle(
    default: CustomStyle<S>,
    style: CustomStyle<S>,
    scope: (StyleScope, NestedStyleProviderStyleScope) -> S,
    enabled: Boolean,
    isError: Boolean,
    interactionSource: InteractionSource,
): FieldStyle {
    // Workaround: the style's node starts listening after the first frame, and a focus requested earlier would be lost.
    val focused by interactionSource.collectIsFocusedAsState()
    val state = rememberUpdatedStyleState(null) {
        it.isEnabled = enabled
        it.isFocused = focused
        it[FieldError] = isError
    }
    val resolvers = rememberStyleResolvers(default, style, scope, state)
    return remember(resolvers, state) { FieldStyle(resolvers, state) }
}

// Copied from Material 3's filled text field tokens: the text is OnSurface, and 38% of it when disabled.
@Composable
private fun inputTextStyle(
    textStyle: TextStyle,
    enabled: Boolean,
): TextStyle {
    val onSurface = KotogramTheme.colors.onSurface
    val color = textStyle.color.takeOrElse { if (enabled) onSurface else onSurface.copy(alpha = DISABLED_ALPHA) }
    return textStyle.merge(TextStyle(color = color))
}

@Composable
private fun cursorColor(isError: Boolean): Color =
    if (isError) KotogramTheme.colors.error else KotogramTheme.colors.primary

@Composable
private fun TextFieldDecoration(
    innerTextField: @Composable () -> Unit,
    isEmpty: Boolean,
    field: FieldStyle,
    texts: TextFieldTexts,
    title: @Composable (() -> Unit)?,
    suggestion: @Composable (() -> Unit)?,
    placeholder: @Composable (() -> Unit)?,
    mask: @Composable (() -> Unit)?,
    leadingIcon: @Composable (() -> Unit)?,
    trailingIcon: @Composable (() -> Unit)?,
    prefix: @Composable (() -> Unit)?,
    suffix: @Composable (() -> Unit)?,
    supportingText: @Composable (() -> Unit)?,
) {
    val properties = field.resolvers.properties
    val state = field.state
    val slotStyle = texts.text.copy(color = Color.Unspecified)
    val measurePolicy = remember(properties) { TextFieldMeasurePolicy(properties) }
    Layout(
        content = {
            Box(Modifier.layoutId(TextFieldSlot.Container).fieldContainer(properties))
            if (title != null) FieldSlot(TitleSlot, state, texts.title, Modifier.layoutId(TextFieldSlot.Title), title)
            if (suggestion != null) {
                FieldSlot(
                    SuggestionSlot,
                    state,
                    texts.suggestion,
                    Modifier.layoutId(TextFieldSlot.Suggestion),
                    suggestion,
                )
            }
            if (leadingIcon != null) {
                FieldSlot(LeadingIconSlot, state, null, Modifier.layoutId(TextFieldSlot.Leading), leadingIcon)
            }
            if (trailingIcon != null) {
                FieldSlot(TrailingIconSlot, state, null, Modifier.layoutId(TextFieldSlot.Trailing), trailingIcon)
            }
            if (prefix != null) FieldSlot(PrefixSlot, state, slotStyle, Modifier.layoutId(TextFieldSlot.Prefix), prefix)
            if (suffix != null) FieldSlot(SuffixSlot, state, slotStyle, Modifier.layoutId(TextFieldSlot.Suffix), suffix)
            if (placeholder != null && isEmpty) {
                FieldSlot(
                    PlaceholderSlot,
                    state,
                    texts.placeholder,
                    Modifier.layoutId(TextFieldSlot.Placeholder),
                    placeholder,
                )
            }
            if (mask != null) FieldSlot(MaskSlot, state, slotStyle, Modifier.layoutId(TextFieldSlot.Mask), mask)
            Box(Modifier.layoutId(TextFieldSlot.Text), propagateMinConstraints = true) {
                innerTextField()
            }
            Box(Modifier.layoutId(TextFieldSlot.Supporting)) {
                AnimatedContent(
                    targetState = supportingText,
                    transitionSpec = { fadeIn(SupportingFadeSpec) togetherWith fadeOut(SupportingFadeSpec) },
                    contentKey = { it != null },
                    label = "SupportingText",
                ) { text ->
                    if (text != null) FieldSlot(SupportingSlot, state, texts.supporting, Modifier, text)
                }
            }
        },
        measurePolicy = measurePolicy,
    )
}

@Composable
private fun FieldSlot(
    key: NestedStyleKey,
    state: StyleState,
    textStyle: TextStyle?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val resolver = rememberNestedStyleResolver(key, state)
    Box(
        modifier.styleable(resolver),
        contentAlignment = if (textStyle ==
            null
        ) Alignment.Center else Alignment.TopStart,
    ) {
        if (textStyle == null) content() else ProvideTextStyle(textStyle, content)
    }
}

internal fun Modifier.fieldContainer(style: StyleResolver): Modifier = drawWithCache {
    val shape = style.resolve { FieldContainerShape.value }
    val thickness = style.resolve { FieldIndicatorThickness.value }.toPx()
    val outline = shape.createOutline(size, layoutDirection, this)
    val indicatorOutline = shape.createOutline(
        Size(size.width - thickness, size.height - thickness),
        layoutDirection,
        this,
    )
    onDrawWithContent {
        drawOutline(outline, style.resolve { FieldContainerColor.value })
        drawContent()
        translate(thickness / 2, thickness / 2) {
            drawOutline(indicatorOutline, style.resolve { FieldIndicatorColor.value }, style = Stroke(thickness))
        }
    }
}

private enum class TextFieldSlot {
    Container,
    Title,
    Suggestion,
    Leading,
    Trailing,
    Prefix,
    Suffix,
    Placeholder,
    Mask,
    Text,
    Supporting,
}

private class TextFieldMeasurePolicy(
    private val style: StyleResolver,
) : MeasurePolicy {
    override fun MeasureScope.measure(
        measurables: List<Measurable>,
        constraints: Constraints,
    ): MeasureResult {
        val contentPadding = style.resolve { FieldPadding.value }
        val minHeight = style.resolve { ContainerMinHeight.value }
        val iconGap = style.resolve { IconGap.value }
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val leading = measurables.measure(TextFieldSlot.Leading, loose)
        val trailing = measurables.measure(TextFieldSlot.Trailing, loose)
        val start = if (leading == null) contentPadding.calculateStartPadding(layoutDirection) else iconGap
        val end = if (trailing == null) contentPadding.calculateEndPadding(layoutDirection) else iconGap
        val top = contentPadding.calculateTopPadding().roundToPx()
        val vertical = top + contentPadding.calculateBottomPadding().roundToPx()
        var occupied = leading.widthOrZero + trailing.widthOrZero + start.roundToPx() + end.roundToPx()
        val prefix = measurables.measure(TextFieldSlot.Prefix, loose.offset(horizontal = -occupied))
        occupied += prefix.widthOrZero
        val suffix = measurables.measure(TextFieldSlot.Suffix, loose.offset(horizontal = -occupied))
        occupied += suffix.widthOrZero

        val textConstraints = constraints.copy(minHeight = 0).offset(horizontal = -occupied, vertical = -vertical)
        val text = measurables.measure(TextFieldSlot.Text, textConstraints)!!
        val placeholder = measurables.measure(TextFieldSlot.Placeholder, textConstraints.copy(minWidth = 0))
        val mask = measurables.measure(TextFieldSlot.Mask, textConstraints.copy(minWidth = 0))
        val contentHeight =
            maxOf(text.height, placeholder.heightOrZero, mask.heightOrZero, prefix.heightOrZero, suffix.heightOrZero)
        val width = constraints.constrainWidth(occupied + maxOf(text.width, placeholder.widthOrZero, mask.widthOrZero))
        val height = maxOf(
            minHeight.roundToPx(),
            contentHeight + vertical,
            leading.heightOrZero,
            trailing.heightOrZero,
        )
        val container = measurables.measure(TextFieldSlot.Container, Constraints.fixed(width, height))!!

        val aside = Constraints(maxWidth = width)
        val title = measurables.measure(TextFieldSlot.Title, aside)
        val suggestion = measurables.measure(TextFieldSlot.Suggestion, aside)
        val supporting = measurables.measure(TextFieldSlot.Supporting, aside)
        val containerTop = title.heightOrZero + suggestion.heightOrZero

        return layout(width, constraints.constrainHeight(containerTop + height + supporting.heightOrZero)) {
            title?.placeRelative(0, 0)
            suggestion?.placeRelative(0, title.heightOrZero)
            container.placeRelative(0, containerTop)
            leading?.placeRelative(0, containerTop + (height - leading.height) / 2)
            trailing?.placeRelative(width - trailing.width, containerTop + (height - trailing.height) / 2)
            val contentTop = containerTop + top + (height - vertical - contentHeight) / 2
            val contentStart = leading.widthOrZero + start.roundToPx()
            prefix?.placeRelative(contentStart, contentTop)
            placeholder?.placeRelative(
                contentStart + prefix.widthOrZero,
                contentTop + (contentHeight - placeholder.height) / 2,
            )
            mask?.placeRelative(contentStart + prefix.widthOrZero, contentTop + (contentHeight - mask.height) / 2)
            text.placeRelative(contentStart + prefix.widthOrZero, contentTop)
            suffix?.placeRelative(width - trailing.widthOrZero - end.roundToPx() - suffix.width, contentTop)
            supporting?.placeRelative(0, containerTop + height)
        }
    }
}

private fun List<Measurable>.measure(
    slot: TextFieldSlot,
    constraints: Constraints,
): Placeable? = firstOrNull { it.layoutId == slot }?.measure(constraints)

private val Placeable?.widthOrZero: Int get() = this?.width ?: 0

private val Placeable?.heightOrZero: Int get() = this?.height ?: 0

private val SecureTextFieldKeyboardOptions =
    KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Password)

private const val DEFAULT_OBFUSCATION_CHARACTER: Char = '•'

@PreviewKotogram
@Composable
private fun TextFieldPreview() {
    val spacing = KotogramTheme.spacing
    Column(Modifier.padding(spacing.large), verticalArrangement = Arrangement.spacedBy(spacing.large)) {
        TextField(
            state = rememberTextFieldState(),
            title = { Text("Username") },
            suggestion = { Text("Try kotogram_cat") },
            placeholder = { Text("Enter a username") },
            prefix = { Text("@") },
            supportingText = { Text("You can use a–z, 0–9 and underscores.") },
        )
        TextField(
            state = rememberTextFieldState("admin"),
            prefix = { Text("@") },
            supportingText = { Text("This username is already taken.") },
            isError = true,
        )
        SecureTextField(
            state = rememberTextFieldState("kotogram"),
            placeholder = { Text("Your password") },
        )
        TextField(state = rememberTextFieldState("Disabled"), enabled = false)
    }
}

@PreviewKotogramLaptop
@Composable
private fun TextFieldLaptopPreview() = TextFieldPreview()

@Suppress("MagicNumber")
fun interface TextFieldStyle : CustomStyle<TextFieldStyleScope> {
    companion object : TextFieldStyle {
        override fun TextFieldStyleScope.applyStyle() {}

        val Default = TextFieldStyle {
            val colors = theme.colors
            val spacing = theme.spacing
            val disabled = colors.onSurface.copy(alpha = DISABLED_ALPHA)
            minWidth(280.dp)
            containerMinHeight(50.dp)
            containerShape(theme.shapes.medium)
            containerColor(colors.surfaceContainerHighest)
            fieldPadding(PaddingValues(horizontal = 16.dp, vertical = 12.dp))
            iconGap(4.dp)
            indicatorThickness(2.dp)
            animate(ColorSpec) {
                indicatorColor(Color.Transparent)
                focused { indicatorColor(colors.primary) }
                state(FieldError) { indicatorColor(colors.error) }
                disabled { indicatorColor(Color.Transparent) }
            }
            title {
                contentPadding(start = 16.dp, top = 0.dp, end = 16.dp, bottom = spacing.extraSmall)
                animate(ColorSpec) {
                    contentColor(colors.onSurfaceVariant)
                    disabled { contentColor(disabled) }
                }
            }
            suggestion {
                contentPadding(start = 16.dp, top = 0.dp, end = 16.dp, bottom = spacing.extraSmall)
                animate(ColorSpec) {
                    contentColor(colors.onSurfaceVariant)
                    disabled { contentColor(disabled) }
                }
            }
            supporting {
                contentPadding(start = 16.dp, top = spacing.small, end = 16.dp, bottom = 0.dp)
                animate(ColorSpec) {
                    contentColor(colors.onSurfaceVariant)
                    state(FieldError) { contentColor(colors.error) }
                    disabled { contentColor(disabled) }
                }
            }
            leadingIcon {
                externalPaddingStart(8.dp)
                size(32.dp)
                contentColor(colors.onSurfaceVariant)
                disabled { contentColor(disabled) }
            }
            trailingIcon {
                externalPaddingEnd(8.dp)
                size(32.dp)
                contentColor(colors.onSurfaceVariant)
                disabled { contentColor(disabled) }
            }
            prefix {
                contentPaddingEnd(6.dp)
                contentColor(colors.onSurfaceVariant)
                disabled { contentColor(disabled) }
            }
            suffix {
                contentPaddingStart(6.dp)
                contentColor(colors.onSurfaceVariant)
                disabled { contentColor(disabled) }
            }
            placeholder {
                contentColor(colors.onSurfaceVariant)
                disabled { contentColor(disabled) }
            }
            mask {
                contentColor(colors.onSurfaceVariant)
                disabled { contentColor(disabled) }
            }
        }

        val Adaptive = Default then TextFieldStyle {
            laptop {
                val small = theme.spacing.small
                containerMinHeight(40.dp)
                fieldPadding(PaddingValues(small))
                animate(ColorSpec) {
                    focused { indicatorColor(Color.Transparent) }
                    state(FieldError) { indicatorColor(Color.Transparent) }
                }
                title { contentPadding(start = small, top = 0.dp, end = small, bottom = theme.spacing.extraSmall) }
                suggestion { contentPadding(start = small, top = 0.dp, end = small, bottom = theme.spacing.extraSmall) }
                supporting { contentPadding(start = small, top = small, end = small, bottom = 0.dp) }
                leadingIcon {
                    externalPaddingStart(6.dp)
                    size(28.dp)
                }
                trailingIcon {
                    externalPaddingEnd(6.dp)
                    size(28.dp)
                }
                prefix { contentPaddingEnd(4.dp) }
                suffix { contentPaddingStart(4.dp) }
            }
        }
    }
}

@Suppress("TooManyFunctions")
interface TextFieldStyleScope :
    StyleScope,
    NestedStyleProviderStyleScope {
    fun containerMinHeight(value: Dp) = ContainerMinHeight.provide(value)

    fun containerShape(value: Shape) = FieldContainerShape.provide(value)

    fun containerColor(value: Color) = FieldContainerColor.provide(value)

    fun fieldPadding(value: PaddingValues) = FieldPadding.provide(value)

    fun iconGap(value: Dp) = IconGap.provide(value)

    fun indicatorThickness(value: Dp) = FieldIndicatorThickness.provide(value)

    fun indicatorColor(value: Color) = FieldIndicatorColor.provide(value)

    fun title(style: Style) = provideNestedStyle(TitleSlot, style.toCommonStyle())

    fun suggestion(style: Style) = provideNestedStyle(SuggestionSlot, style.toCommonStyle())

    fun supporting(style: Style) = provideNestedStyle(SupportingSlot, style.toCommonStyle())

    fun leadingIcon(style: Style) = provideNestedStyle(LeadingIconSlot, style.toCommonStyle())

    fun trailingIcon(style: Style) = provideNestedStyle(TrailingIconSlot, style.toCommonStyle())

    fun prefix(style: Style) = provideNestedStyle(PrefixSlot, style.toCommonStyle())

    fun suffix(style: Style) = provideNestedStyle(SuffixSlot, style.toCommonStyle())

    fun placeholder(style: Style) = provideNestedStyle(PlaceholderSlot, style.toCommonStyle())

    fun mask(style: Style) = provideNestedStyle(MaskSlot, style.toCommonStyle())
}

internal class TextFieldStyleScopeImpl(
    style: StyleScope,
    nested: NestedStyleProviderStyleScope,
) : StyleScope by style,
    NestedStyleProviderStyleScope by nested,
    TextFieldStyleScope

internal val FieldError = StyleStateKey(false)
private val TitleSlot = NestedStyleKey("TextField.Title")
private val SuggestionSlot = NestedStyleKey("TextField.Suggestion")
private val SupportingSlot = NestedStyleKey("TextField.Supporting")
private val LeadingIconSlot = NestedStyleKey("TextField.LeadingIcon")
private val TrailingIconSlot = NestedStyleKey("TextField.TrailingIcon")
private val PrefixSlot = NestedStyleKey("TextField.Prefix")
private val SuffixSlot = NestedStyleKey("TextField.Suffix")
private val PlaceholderSlot = NestedStyleKey("TextField.Placeholder")
private val MaskSlot = NestedStyleKey("TextField.Mask")
private val ContainerMinHeight = stylePropertyOf("TextField.ContainerMinHeight", ::lerp) { 0.dp }
internal val FieldContainerShape = stylePropertyOf<Shape>("TextField.ContainerShape") { RectangleShape }
internal val FieldContainerColor = stylePropertyOf("TextField.ContainerColor", ::lerp) { Color.Unspecified }
private val FieldPadding = stylePropertyOf<PaddingValues>("TextField.FieldPadding") { PaddingValues() }
private val IconGap = stylePropertyOf("TextField.IconGap", ::lerp) { 0.dp }
internal val FieldIndicatorThickness = stylePropertyOf("TextField.IndicatorThickness", ::lerp) { 0.dp }
internal val FieldIndicatorColor = stylePropertyOf("TextField.IndicatorColor", ::lerp) { Color.Unspecified }
private val ColorSpec = tween<Float>(durationMillis = 150)
private val SupportingFadeSpec = tween<Float>(durationMillis = 200)
private const val DISABLED_ALPHA = 0.38f
