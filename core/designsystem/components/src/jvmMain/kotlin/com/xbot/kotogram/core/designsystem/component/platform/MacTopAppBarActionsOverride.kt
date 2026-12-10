package com.xbot.kotogram.core.designsystem.component.platform

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.appkit.MacGlassButtonGroup
import com.xbot.kotogram.core.designsystem.component.TopAppBarActionsOverride
import com.xbot.kotogram.core.designsystem.component.TopAppBarActionsOverrideScope
import com.xbot.kotogram.core.designsystem.component.TopAppBarItem
import com.xbot.kotogram.core.designsystem.component.TopAppBarItemButton
import com.xbot.kotogram.core.designsystem.extensions.isDark
import com.xbot.kotogram.core.designsystem.extensions.toPng
import dev.nucleusframework.window.tao.NativeView
import dev.nucleusframework.window.tao.nucleusNsPlatformView

internal object MacTopAppBarActionsOverride : TopAppBarActionsOverride {
    @Composable
    override fun TopAppBarActionsOverrideScope.Actions() {
        val grouped = grouped
        if (grouped.isNotEmpty()) GlassGroup(grouped)
        separate.forEach { TopAppBarItemButton(it, height) }
    }
}

@Composable
private fun TopAppBarActionsOverrideScope.GlassGroup(items: List<TopAppBarItem>) {
    val group = remember { MacGlassButtonGroup() }
    val currentItems by rememberUpdatedState(items)
    LaunchedEffect(group) {
        group.clicks().collect { index -> currentItems.getOrNull(index)?.takeIf { it.enabled }?.onClick?.invoke() }
    }
    val density = LocalDensity.current
    val iconSize = height * GLASS_ICON_PROPORTION
    val icons = items.map { item ->
        key(item.icon) {
            val bitmap = item.icon?.let { rememberIconBitmap(it, iconSize, Color.Black) }
            bitmap to remember(bitmap) { bitmap?.toPng() }
        }
    }
    val dark = KotogramTheme.colors.surface.isDark()
    val tint = contentColor.toArgb()
    NativeView(
        factory = { nucleusNsPlatformView(handle = { group.viewHandle }, onDispose = group::close) },
        modifier = Modifier.size(width = height * items.size, height = height),
        update = {
            group.isDark = dark
            group.tintColor = tint
            group.setItemCount(items.size)
            items.forEachIndexed { index, item ->
                group.setItem(
                    index = index,
                    png = icons[index].second ?: ByteArray(0),
                    points = ((icons[index].first?.width ?: 0) / density.density).toDouble(),
                    label = item.label,
                    enabled = item.enabled,
                )
            }
        },
        placedAsOverlay = true,
    )
}
