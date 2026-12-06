@file:OptIn(ExperimentalFoundationStyleApi::class)

package com.xbot.kotogram.core.designsystem.component.platform

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.style.ExperimentalFoundationStyleApi
import androidx.compose.foundation.style.stylePlacement
import androidx.compose.foundation.style.styleResolver
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.toArgb
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.appkit.MacGlassIconButton
import com.xbot.kotogram.core.designsystem.component.GlassIconButtonOverride
import com.xbot.kotogram.core.designsystem.component.GlassIconButtonOverrideScope
import com.xbot.kotogram.core.designsystem.component.IconButtonIconSize
import com.xbot.kotogram.core.designsystem.component.rememberIconButtonResolver
import com.xbot.kotogram.core.designsystem.extensions.isDark
import com.xbot.kotogram.core.designsystem.extensions.toPng
import dev.nucleusframework.window.tao.NativeView
import dev.nucleusframework.window.tao.nucleusNsPlatformView

internal object MacGlassIconButtonOverride : GlassIconButtonOverride {
    @Composable
    override fun GlassIconButtonOverrideScope.GlassIconButton() {
        val currentOnClick by rememberUpdatedState(onClick)
        val currentEnabled by rememberUpdatedState(enabled)
        val button = remember { MacGlassIconButton() }
        LaunchedEffect(button) {
            button.clicks().collect { if (currentEnabled) currentOnClick() }
        }
        // Workaround: AppKit tints template images only on borderless buttons, so the icon comes in its colour.
        val colors = KotogramTheme.colors
        val iconColor = when {
            prominent -> colors.onPrimary
            enabled -> colors.onSurface
            else -> colors.onSurface.copy(alpha = DISABLED_ALPHA)
        }
        val bitmap = rememberIconBitmap(icon, IconButtonIconSize, iconColor)
        val png = remember(bitmap) { bitmap.toPng() }
        val points = IconButtonIconSize.value.toDouble()
        val resolver = rememberIconButtonResolver(style, enabled, null)
        val bezel = if (prominent) colors.primary.toArgb() else 0
        LaunchedEffect(button, png, points) {
            png?.let { button.setImage(it, points) }
        }
        val dark = KotogramTheme.colors.surface.isDark()
        NativeView(
            factory = { nucleusNsPlatformView(handle = { button.viewHandle }, onDispose = button::close) },
            modifier = modifier
                .minimumInteractiveComponentSize()
                .styleResolver(resolver)
                .stylePlacement(resolver),
            update = {
                button.accessibilityLabel = contentDescription
                button.isDark = dark
                button.isEnabled = enabled
                button.bezelColor = bezel
            },
            placedAsOverlay = true,
        )
    }
}

private const val DISABLED_ALPHA = 0.38f
