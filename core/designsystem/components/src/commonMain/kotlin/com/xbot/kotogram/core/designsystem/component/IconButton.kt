@file:OptIn(ExperimentalFoundationStyleApi::class)

package com.xbot.kotogram.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.style.CustomStyle
import androidx.compose.foundation.style.ExperimentalFoundationStyleApi
import androidx.compose.foundation.style.StyleResolver
import androidx.compose.foundation.style.StyleScope
import androidx.compose.foundation.style.contentColor
import androidx.compose.foundation.style.disabled
import androidx.compose.foundation.style.rememberUpdatedStyleState
import androidx.compose.foundation.style.size
import androidx.compose.foundation.style.styleable
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.PreviewKotogram
import com.xbot.kotogram.core.designsystem.PreviewKotogramLaptop
import com.xbot.kotogram.core.designsystem.icon.KotogramIcons
import com.xbot.kotogram.core.designsystem.icon.rememberIconPainter
import com.xbot.kotogram.core.designsystem.style.laptop
import com.xbot.kotogram.core.designsystem.style.rememberStyleResolver
import com.xbot.kotogram.core.designsystem.style.theme
import com.xbot.kotogram.core.designsystem.style.then

@Composable
fun IconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: IconButtonStyle = IconButtonStyle,
) {
    StyledIconButton(icon, contentDescription, onClick, enabled, style, modifier)
}

@Composable
internal fun StyledIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    enabled: Boolean,
    style: CustomStyle<IconButtonStyleScope>,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val resolver = rememberIconButtonResolver(style, enabled, interactionSource)
    val painter = rememberIconPainter(icon)
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .styleable(resolver)
            .clickable(
                interactionSource = interactionSource,
                indication = KotogramTheme.indication,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Spacer(
            Modifier
                .size(IconButtonIconSize)
                .then(
                    if (contentDescription == null) {
                        Modifier
                    } else {
                        Modifier.semantics {
                            this.contentDescription = contentDescription
                            role = Role.Image
                        }
                    },
                )
                .drawBehind {
                    with(painter) { draw(size, colorFilter = ColorFilter.tint(resolver.resolve { contentColor })) }
                },
        )
    }
}

@PreviewKotogram
@Composable
private fun IconButtonPreview() {
    Row(
        modifier = Modifier.padding(KotogramTheme.spacing.large),
        horizontalArrangement = Arrangement.spacedBy(KotogramTheme.spacing.small),
    ) {
        IconButton(KotogramIcons.Close, contentDescription = null, onClick = {})
        IconButton(KotogramIcons.Search, contentDescription = null, onClick = {})
        IconButton(KotogramIcons.More, contentDescription = null, onClick = {}, enabled = false)
    }
}

@PreviewKotogramLaptop
@Composable
private fun IconButtonLaptopPreview() = IconButtonPreview()

@Suppress("MagicNumber")
fun interface IconButtonStyle : CustomStyle<IconButtonStyleScope> {
    companion object : IconButtonStyle {
        override fun IconButtonStyleScope.applyStyle() {}

        val Default = IconButtonStyle {
            size(44.dp)
            shape(CircleShape)
            clip()
            contentColor(theme.colors.onSurface)
            disabled { contentColor(theme.colors.onSurface.copy(alpha = 0.38f)) }
        }

        val Adaptive = Default then IconButtonStyle {
            laptop { size(32.dp) }
        }
    }
}

interface IconButtonStyleScope : StyleScope

private class IconButtonStyleScopeImpl(
    style: StyleScope,
) : StyleScope by style,
    IconButtonStyleScope

@Composable
internal fun rememberIconButtonResolver(
    style: CustomStyle<IconButtonStyleScope>,
    enabled: Boolean,
    interactionSource: InteractionSource?,
): StyleResolver {
    val state = rememberUpdatedStyleState(interactionSource) { it.isEnabled = enabled }
    return rememberStyleResolver(IconButtonStyle.Adaptive, style, ::IconButtonStyleScopeImpl, state)
}

internal val ProminentIconButtonStyle = IconButtonStyle {
    background(theme.colors.primary)
    contentColor(theme.colors.onPrimary)
}

internal val IconButtonIconSize = 24.dp
