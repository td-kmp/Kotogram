@file:OptIn(ExperimentalFoundationStyleApi::class)

package com.xbot.kotogram.core.designsystem.component

import androidx.compose.foundation.style.ExperimentalFoundationStyleApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.xbot.kotogram.core.designsystem.style.then

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    prominent: Boolean = false,
    style: IconButtonStyle = IconButtonStyle,
) {
    with(LocalGlassIconButtonOverride.current) {
        GlassIconButtonOverrideScope(icon, contentDescription, onClick, modifier, enabled, prominent, style)
            .GlassIconButton()
    }
}

internal interface GlassIconButtonOverride {
    @Composable
    fun GlassIconButtonOverrideScope.GlassIconButton()
}

internal class GlassIconButtonOverrideScope(
    val icon: ImageVector,
    val contentDescription: String?,
    val onClick: () -> Unit,
    val modifier: Modifier,
    val enabled: Boolean,
    val prominent: Boolean,
    val style: IconButtonStyle,
)

internal object DefaultGlassIconButtonOverride : GlassIconButtonOverride {
    @Composable
    override fun GlassIconButtonOverrideScope.GlassIconButton() {
        StyledIconButton(
            icon,
            contentDescription,
            onClick,
            enabled,
            if (prominent) style then ProminentIconButtonStyle else style,
            modifier,
        )
    }
}

internal val LocalGlassIconButtonOverride: ProvidableCompositionLocal<GlassIconButtonOverride> =
    staticCompositionLocalOf { DefaultGlassIconButtonOverride }
