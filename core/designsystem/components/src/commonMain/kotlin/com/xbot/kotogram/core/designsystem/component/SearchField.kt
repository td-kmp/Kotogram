@file:OptIn(androidx.compose.foundation.style.ExperimentalFoundationStyleApi::class)

package com.xbot.kotogram.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.style.CustomStyle
import androidx.compose.foundation.style.ExperimentalFoundationStyleApi
import androidx.compose.foundation.style.NestedStyleProviderStyleScope
import androidx.compose.foundation.style.StyleScope
import androidx.compose.foundation.style.contentColor
import androidx.compose.foundation.style.focused
import androidx.compose.foundation.style.size
import androidx.compose.foundation.style.stylePropertyOf
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.PreviewKotogram
import com.xbot.kotogram.core.designsystem.PreviewKotogramLaptop
import com.xbot.kotogram.core.designsystem.icon.KotogramIcons
import com.xbot.kotogram.core.designsystem.style.laptop
import com.xbot.kotogram.core.designsystem.style.mediaQueryInfo
import com.xbot.kotogram.core.designsystem.style.theme
import com.xbot.kotogram.core.designsystem.style.then
import com.xbot.kotogram.core.designsystem.theme.currentPlatform
import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.chatlistapps_clear
import com.xbot.kotogram.core.resources.navigation_back
import com.xbot.kotogram.core.resources.stringResource

@Composable
fun SearchField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    onCancel: (() -> Unit)? = null,
    style: SearchFieldStyle = SearchFieldStyle,
) {
    SearchField(state, rememberSearchTextStyle(), modifier, placeholder, onCancel, style)
}

@Composable
internal fun SearchField(
    state: TextFieldState,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    onCancel: (() -> Unit)? = null,
    style: SearchFieldStyle = SearchFieldStyle,
) {
    with(LocalSearchFieldOverride.current) {
        SearchFieldOverrideScope(state, placeholder, onCancel, modifier, style, textStyle).SearchField()
    }
}

internal interface SearchFieldOverride {
    @Composable
    fun SearchFieldOverrideScope.SearchField()
}

internal class SearchFieldOverrideScope(
    val state: TextFieldState,
    val placeholder: String,
    val onCancel: (() -> Unit)?,
    val modifier: Modifier,
    val style: SearchFieldStyle,
    val textStyle: TextStyle,
)

internal object DefaultSearchFieldOverride : SearchFieldOverride {
    @Composable
    override fun SearchFieldOverrideScope.SearchField() {
        val interactionSource = remember { MutableInteractionSource() }
        val field = rememberFieldStyle(
            SearchFieldStyle.Adaptive,
            style,
            ::SearchFieldStyleScopeImpl,
            enabled = true,
            isError = false,
            interactionSource = interactionSource,
        )
        val properties = field.resolvers.properties
        TextField(
            state = state,
            field = field,
            texts = rememberSearchTexts(textStyle),
            modifier = modifier.graphicsLayer {
                shadowElevation = properties.resolve { ShadowElevation.value }.toPx()
                shape = properties.resolve { FieldContainerShape.value }
                clip = false
            },
            placeholder = { Text(placeholder, maxLines = 1) },
            leadingIcon = {
                val cancel = onCancel
                if (cancel == null) {
                    Icon(KotogramIcons.Search, contentDescription = null)
                } else {
                    Icon(
                        imageVector = KotogramIcons.Back,
                        contentDescription = stringResource(Res.string.navigation_back),
                        modifier = Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = cancel),
                    )
                }
            },
            trailingIcon = if (state.text.isEmpty()) {
                null
            } else {
                {
                    Icon(
                        imageVector = KotogramIcons.Clear,
                        contentDescription = stringResource(Res.string.chatlistapps_clear),
                        modifier = Modifier.clip(CircleShape).clickable(role = Role.Button) { state.clearText() },
                    )
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            lineLimits = TextFieldLineLimits.SingleLine,
            interactionSource = interactionSource,
        )
    }
}

internal val LocalSearchFieldOverride: ProvidableCompositionLocal<SearchFieldOverride> =
    staticCompositionLocalOf { DefaultSearchFieldOverride }

@Composable
internal fun rememberSearchTextStyle(): TextStyle {
    val typography = KotogramTheme.typography
    val onSurface = KotogramTheme.colors.onSurface
    val emphasized = currentPlatform.isApple && !mediaQueryInfo().isLaptop
    return remember(typography, onSurface, emphasized) {
        (if (emphasized) typography.bodyLargeEmphasized else typography.bodyLarge).merge(color = onSurface)
    }
}

@Composable
private fun rememberSearchTexts(textStyle: TextStyle): TextFieldTexts {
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

@PreviewKotogram
@Composable
private fun SearchFieldPreview() {
    SearchField(
        state = rememberTextFieldState(),
        modifier = Modifier.fillMaxWidth().padding(KotogramTheme.spacing.large),
        placeholder = "Search",
    )
}

@PreviewKotogramLaptop
@Composable
private fun SearchFieldLaptopPreview() = SearchFieldPreview()

@Suppress("MagicNumber")
fun interface SearchFieldStyle : CustomStyle<SearchFieldStyleScope> {
    companion object : SearchFieldStyle {
        override fun SearchFieldStyleScope.applyStyle() {}

        val Default = SearchFieldStyle {
            val colors = theme.colors
            val icon = if (currentPlatform.isApple) colors.onSurface else colors.onSurfaceVariant
            minWidth(0.dp)
            containerMinHeight(SearchFieldHeight)
            containerShape(CircleShape)
            fieldPadding(PaddingValues(horizontal = 16.dp))
            indicatorColor(Color.Transparent)
            focused { indicatorColor(Color.Transparent) }
            placeholder { contentColor(colors.onSurfaceVariant) }
            leadingIcon {
                externalPaddingStart(8.dp)
                size(32.dp)
                contentColor(icon)
            }
            trailingIcon {
                externalPaddingEnd(8.dp)
                size(32.dp)
                contentColor(icon)
            }
            shadowElevation(0.dp)
        }

        val Adaptive = TextFieldStyle.Adaptive then Default then SearchFieldStyle {
            laptop {
                containerMinHeight(LaptopSearchFieldHeight)
                fieldPadding(PaddingValues(horizontal = 10.dp))
                leadingIcon {
                    externalPaddingStart(4.dp)
                    size(24.dp)
                }
                trailingIcon {
                    externalPaddingEnd(4.dp)
                    size(24.dp)
                }
            }
        }
    }
}

interface SearchFieldStyleScope : TextFieldStyleScope {
    fun shadowElevation(value: Dp) = ShadowElevation.provide(value)
}

private class SearchFieldStyleScopeImpl(
    style: StyleScope,
    nested: NestedStyleProviderStyleScope,
) : StyleScope by style,
    NestedStyleProviderStyleScope by nested,
    SearchFieldStyleScope

private val ShadowElevation = stylePropertyOf("SearchField.ShadowElevation", ::lerp) { 0.dp }
internal val SearchFieldHeight = 48.dp
internal val LaptopSearchFieldHeight = 32.dp
