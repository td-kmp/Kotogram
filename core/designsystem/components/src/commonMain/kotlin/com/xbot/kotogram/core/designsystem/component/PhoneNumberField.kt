@file:OptIn(androidx.compose.foundation.style.ExperimentalFoundationStyleApi::class)

package com.xbot.kotogram.core.designsystem.component

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.style.CustomStyle
import androidx.compose.foundation.style.StyleScope
import androidx.compose.foundation.style.animate
import androidx.compose.foundation.style.contentColor
import androidx.compose.foundation.style.contentPadding
import androidx.compose.foundation.style.focused
import androidx.compose.foundation.style.rememberUpdatedStyleState
import androidx.compose.foundation.style.state
import androidx.compose.foundation.style.styleGraphicsLayer
import androidx.compose.foundation.style.stylePlacement
import androidx.compose.foundation.style.styleResolver
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.insert
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.icon.KotogramIcons
import com.xbot.kotogram.core.designsystem.style.laptop
import com.xbot.kotogram.core.designsystem.style.mediaQueryInfo
import com.xbot.kotogram.core.designsystem.style.rememberStyleResolver
import com.xbot.kotogram.core.designsystem.style.theme
import com.xbot.kotogram.core.designsystem.style.then

@Composable
fun PhoneNumberField(
    country: String,
    onCountryClick: () -> Unit,
    state: TextFieldState,
    callingCodeLength: Int,
    numberPattern: String,
    numberPlaceholder: String,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
    countryPlaceholder: String = "",
    readOnly: Boolean = false,
    isError: Boolean = false,
    focusRequester: FocusRequester = remember { FocusRequester() },
    style: PhoneNumberFieldStyle = PhoneNumberFieldStyle,
    countryMenu: @Composable () -> Unit = {},
) {
    val format = remember(callingCodeLength, numberPattern) { PhoneNumberFormat(callingCodeLength, numberPattern) }
    val interactionSource = remember { MutableInteractionSource() }
    // Workaround: the style's node starts listening after the first frame, and a focus requested earlier would be lost.
    val focused by interactionSource.collectIsFocusedAsState()
    val cardState = rememberUpdatedStyleState(null) {
        it.isFocused = focused
        it[FieldError] = isError
    }
    val card = rememberStyleResolver(PhoneNumberFieldStyle.Adaptive, style, ::PhoneNumberFieldStyleScopeImpl, cardState)
    val rows = rememberPhoneRows()
    Column(
        modifier
            .styleResolver(card)
            .stylePlacement(card)
            .fieldContainer(card)
            .styleGraphicsLayer(card),
    ) {
        Box {
            ListItem(
                headlineContent = {
                    Text(
                        text = country.ifEmpty { countryPlaceholder },
                        color = if (country.isEmpty()) rows.hintColor else Color.Unspecified,
                        style = LocalTextStyle.current.merge(rows.countryTextStyle),
                        overflow = TextOverflow.Ellipsis,
                        maxLines = 1,
                    )
                },
                modifier = Modifier.semantics { role = Role.DropdownList },
                trailingContent = {
                    Icon(KotogramIcons.ChevronRight, contentDescription = null, Modifier.size(rows.chevronSize))
                },
                onClick = onCountryClick.takeUnless { readOnly },
                position = ListItemPosition.First,
                style = rows.countryStyle,
            )
            countryMenu()
        }
        TextField(
            state = state,
            field = rememberFieldStyle(
                TextFieldStyle.Adaptive,
                rows.numberStyle,
                ::TextFieldStyleScopeImpl,
                enabled = true,
                isError = isError,
                interactionSource = interactionSource,
            ),
            texts = rememberNumberTexts(rows.numberTextStyle),
            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            readOnly = readOnly,
            placeholder = { Text(numberPlaceholder, maxLines = 1) },
            mask = { Text(format.mask(state.text, numberPlaceholder), color = rows.hintColor, maxLines = 1) },
            isError = isError,
            inputTransformation = DigitsOnly,
            outputTransformation = format,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
            onKeyboardAction = { onSubmit() },
            lineLimits = TextFieldLineLimits.SingleLine,
            interactionSource = interactionSource,
        )
    }
}

private class PhoneNumberFormat(
    private val callingCodeLength: Int,
    private val pattern: String,
) : OutputTransformation {
    override fun TextFieldBuffer.transformOutput() {
        format(originalText).forEachIndexed { index, char ->
            if (!char.isDigit()) insert(index, char.toString())
        }
    }

    fun mask(
        digits: CharSequence,
        placeholder: String,
    ): AnnotatedString {
        val code = digits.length.coerceAtMost(callingCodeLength)
        if (code == 0) return AnnotatedString("")
        val onlyCode = digits.length == code
        val written = format(digits)
        val rest = if (pattern.isEmpty() && onlyCode) placeholder else pattern
        val typed = (written.length - code - PLUS_AND_SPACE).coerceIn(0, rest.length)
        return buildAnnotatedString {
            withStyle(SpanStyle(color = Color.Transparent)) { append(if (onlyCode) "$written " else written) }
            append(rest.drop(typed))
        }
    }

    private fun format(digits: CharSequence): String = buildString {
        if (digits.isEmpty()) return@buildString
        val code = digits.length.coerceAtMost(callingCodeLength)
        append('+').append(digits, 0, code)
        if (digits.length == code) return@buildString
        if (code > 0) append(' ')
        var next = code
        for (slot in pattern) {
            if (next == digits.length) break
            append(if (slot.isDigit() || slot == '-') digits[next++] else slot)
        }
        append(digits, next, digits.length)
    }
}

private object DigitsOnly : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        val digits = asCharSequence().filter(Char::isDigit).take(MAX_DIGITS)
        if (!asCharSequence().contentEquals(digits)) replace(0, length, digits)
    }
}

private const val MAX_DIGITS = 15
private const val PLUS_AND_SPACE = 2

@Immutable
private class PhoneRows(
    val countryStyle: ListItemStyle,
    val numberStyle: TextFieldStyle,
    val countryTextStyle: TextStyle,
    val numberTextStyle: TextStyle,
    val hintColor: Color,
    val chevronSize: Dp,
)

@Composable
private fun rememberPhoneRows(): PhoneRows {
    val theme = KotogramTheme.values
    val laptop = mediaQueryInfo().isLaptop
    return remember(theme, laptop) {
        val height = if (laptop) 40.dp else 50.dp
        val padding = if (laptop) PaddingValues(
            theme.spacing.small,
        ) else PaddingValues(horizontal = 16.dp, vertical = 12.dp)
        val separator = theme.colors.outline.copy(alpha = SEPARATOR_ALPHA)
        val hint = theme.colors.onSurfaceVariant
        PhoneRows(
            countryStyle = ListItemStyle {
                minHeight(height)
                contentPadding(padding)
                groupShape(RoundedCornerShape(0.dp))
                background(Color.Transparent)
                dividerColor(separator)
            },
            numberStyle = TextFieldStyle {
                minWidth(0.dp)
                containerMinHeight(height)
                containerShape(RectangleShape)
                containerColor(Color.Transparent)
                fieldPadding(padding)
                placeholder { contentColor(hint) }
                indicatorColor(Color.Transparent)
                focused { indicatorColor(Color.Transparent) }
                state(FieldError) { indicatorColor(Color.Transparent) }
            },
            countryTextStyle = theme.typography.bodyLarge.merge(color = theme.colors.onSurface),
            numberTextStyle = theme.typography.bodyLarge.merge(
                fontFamily = FontFamily.Monospace,
                color = theme.colors.onSurface,
            ),
            hintColor = hint,
            chevronSize = if (laptop) 20.dp else 24.dp,
        )
    }
}

@Suppress("MagicNumber")
fun interface PhoneNumberFieldStyle : CustomStyle<PhoneNumberFieldStyleScope> {
    companion object : PhoneNumberFieldStyle {
        override fun PhoneNumberFieldStyleScope.applyStyle() {}

        val Default = PhoneNumberFieldStyle {
            width(280.dp)
            containerShape(theme.shapes.medium)
            clip()
            containerColor(theme.colors.surfaceContainerHighest)
            indicatorThickness(2.dp)
            animate(tween(150)) {
                indicatorColor(Color.Transparent)
                focused { indicatorColor(theme.colors.primary) }
                state(FieldError) { indicatorColor(theme.colors.error) }
            }
        }

        val Adaptive = Default then PhoneNumberFieldStyle {
            laptop {
                animate(tween(150)) {
                    focused { indicatorColor(Color.Transparent) }
                    state(FieldError) { indicatorColor(Color.Transparent) }
                }
            }
        }
    }
}

interface PhoneNumberFieldStyleScope : StyleScope {
    fun containerShape(value: Shape) {
        FieldContainerShape.provide(value)
        shape(value)
    }

    fun containerColor(value: Color) = FieldContainerColor.provide(value)

    fun indicatorThickness(value: Dp) = FieldIndicatorThickness.provide(value)

    fun indicatorColor(value: Color) = FieldIndicatorColor.provide(value)
}

private class PhoneNumberFieldStyleScopeImpl(
    style: StyleScope,
) : StyleScope by style,
    PhoneNumberFieldStyleScope

private const val SEPARATOR_ALPHA = 0.12f

@Composable
private fun rememberNumberTexts(textStyle: TextStyle): TextFieldTexts {
    val texts = rememberTextFieldTexts()
    return remember(texts, textStyle) {
        TextFieldTexts(
            text = textStyle,
            placeholder = textStyle.copy(color = Color.Unspecified),
            title = texts.title,
            suggestion = texts.suggestion,
            supporting = texts.supporting,
        )
    }
}
