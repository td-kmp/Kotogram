@file:OptIn(ExperimentalFoundationStyleApi::class)

package com.xbot.kotogram.core.designsystem.component.platform

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.style.ExperimentalFoundationStyleApi
import androidx.compose.foundation.style.stylePlacement
import androidx.compose.foundation.style.styleResolver
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.component.GlassIconButtonOverride
import com.xbot.kotogram.core.designsystem.component.GlassIconButtonOverrideScope
import com.xbot.kotogram.core.designsystem.component.IconButtonIconSize
import com.xbot.kotogram.core.designsystem.component.rememberIconButtonResolver
import com.xbot.kotogram.core.designsystem.extensions.isDark
import com.xbot.kotogram.core.designsystem.extensions.toUIColor
import com.xbot.kotogram.core.designsystem.extensions.toUIImage
import platform.UIKit.UIAction
import platform.UIKit.UIButton
import platform.UIKit.UIButtonConfiguration
import platform.UIKit.UIButtonConfigurationCornerStyleCapsule
import platform.UIKit.UIImageRenderingMode
import platform.UIKit.accessibilityLabel

internal object IosGlassIconButtonOverride : GlassIconButtonOverride {
    @Composable
    override fun GlassIconButtonOverrideScope.GlassIconButton() {
        val currentOnClick by rememberUpdatedState(onClick)
        val resolver = rememberIconButtonResolver(style, enabled, null)
        val bitmap = rememberIconBitmap(icon, IconButtonIconSize, Color.Black)
        val scale = LocalDensity.current.density
        val templateImage = remember(bitmap, scale) {
            bitmap.toUIImage(scale)?.imageWithRenderingMode(UIImageRenderingMode.UIImageRenderingModeAlwaysTemplate)
        }
        val colors = KotogramTheme.colors
        val color = when {
            prominent -> colors.onPrimary
            enabled -> colors.onSurface
            else -> colors.onSurface.copy(alpha = DISABLED_ALPHA)
        }.toUIColor()
        val tint = if (prominent) colors.primary.toUIColor() else null
        val dark = KotogramTheme.colors.surface.isDark()
        OverlayView(
            factory = {
                UIButton.buttonWithConfiguration(
                    configuration = UIButtonConfiguration.glassButtonConfiguration(),
                    primaryAction = UIAction.actionWithHandler { currentOnClick() },
                )
            },
            modifier = modifier
                .minimumInteractiveComponentSize()
                .styleResolver(resolver)
                .stylePlacement(resolver),
            update = { button ->
                val configuration = if (tint != null) {
                    UIButtonConfiguration.prominentGlassButtonConfiguration()
                } else {
                    UIButtonConfiguration.glassButtonConfiguration()
                }
                button.configuration = configuration.apply {
                    image = templateImage
                    baseForegroundColor = color
                    cornerStyle = UIButtonConfigurationCornerStyleCapsule
                }
                tint?.let { button.tintColor = it }
                button.overrideUserInterfaceStyle = interfaceStyle(dark)
                button.enabled = enabled
                button.accessibilityLabel = contentDescription
            },
            properties = GlassProperties,
        )
    }
}

private const val DISABLED_ALPHA = 0.38f
