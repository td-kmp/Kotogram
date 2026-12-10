package com.xbot.kotogram.core.designsystem.component.platform

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.uikit.LocalUIViewController
import androidx.compose.ui.unit.dp
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.component.LocalNavigationBarSlot
import com.xbot.kotogram.core.designsystem.component.NavigationBarOverride
import com.xbot.kotogram.core.designsystem.component.NavigationBarOverrideScope
import com.xbot.kotogram.core.designsystem.extensions.isDark
import com.xbot.kotogram.core.designsystem.extensions.toUIColor
import com.xbot.kotogram.core.designsystem.extensions.toUIImage
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.UIKit.UIImage
import platform.UIKit.UIImageRenderingMode
import platform.UIKit.UIViewAutoresizingFlexibleHeight
import platform.UIKit.UIViewAutoresizingFlexibleWidth
import platform.UIKit.addChildViewController
import platform.UIKit.didMoveToParentViewController
import platform.UIKit.removeFromParentViewController
import platform.UIKit.willMoveToParentViewController
import kotlin.math.roundToInt

// Hack: the bar is a child of the controller hosting Compose, over its view; inside an interop view it would take every touch on the screen.
internal object SystemTabBarOverride : NavigationBarOverride {
    @OptIn(ExperimentalForeignApi::class)
    @Composable
    override fun NavigationBarOverrideScope.NavigationBar() {
        val host = LocalUIViewController.current
        val bar = remember { SystemTabBar() }
        val density = LocalDensity.current.density
        val slot = LocalNavigationBarSlot.current
        slot?.search = search
        DisposableEffect(host, bar) {
            host.addChildViewController(bar.controller)
            bar.controller.view.setFrame(bar.view.bounds)
            bar.controller.view.autoresizingMask = UIViewAutoresizingFlexibleWidth or UIViewAutoresizingFlexibleHeight
            host.view.addSubview(bar.view)
            bar.controller.didMoveToParentViewController(host)
            onDispose {
                bar.controller.willMoveToParentViewController(null)
                bar.view.removeFromSuperview()
                bar.controller.removeFromParentViewController()
            }
        }
        DisposableEffect(bar, slot, density) {
            bar.onLayoutChange = {
                slot?.takenInsets = bar.contentInsets(bar.view).useContents {
                    WindowInsets(
                        left = (left * density).roundToInt(),
                        top = (top * density).roundToInt(),
                        right = (right * density).roundToInt(),
                        bottom = (bottom * density).roundToInt(),
                    )
                }
            }
            onDispose { bar.onLayoutChange = null }
        }
        val currentOnSelect by rememberUpdatedState(onSelect)
        val currentSearch by rememberUpdatedState(search)
        DisposableEffect(bar) {
            bar.onSelect = { currentOnSelect(it) }
            bar.onQueryChange = { text ->
                val query = currentSearch?.query
                if (query != null && query.text.toString() != text) query.edit { replace(0, length, text) }
            }
            onDispose {
                bar.onSelect = null
                bar.onQueryChange = null
            }
        }
        val images = items.map { it.icon }.distinct().associateWith { icon ->
            key(icon) { rememberTemplateImage(icon) }
        }
        val dark = KotogramTheme.colors.surface.isDark()
        val tint = KotogramTheme.colors.primary
        val query = search?.query?.text?.toString()
        val shown = slot?.isShown != false
        SideEffect {
            bar.setAppearance(dark, tint.toUIColor())
            bar.setItems(items, images, search?.key, search?.placeholder)
            bar.select(selected)
            if (query != null) bar.setQuery(query)
            bar.setVisible(shown)
        }
        // Hack: UIKit lays the bar at the bottom of the controller's view, so the view takes the whole frame the host gives, a tab's root.
        Box(
            modifier.fillMaxSize().onGloballyPositioned {
                val bounds = it.boundsInWindow()
                bar.setFrame(
                    x = (bounds.left / density).toDouble(),
                    y = (bounds.top / density).toDouble(),
                    width = (bounds.width / density).toDouble(),
                    height = (bounds.height / density).toDouble(),
                )
            },
        )
    }
}

@Composable
private fun rememberTemplateImage(icon: ImageVector): UIImage? {
    val bitmap = rememberIconBitmap(icon, TabIconSize, Color.Black)
    val scale = LocalDensity.current.density
    return remember(bitmap, scale) {
        bitmap.toUIImage(scale)?.imageWithRenderingMode(UIImageRenderingMode.UIImageRenderingModeAlwaysTemplate)
    }
}

private val TabIconSize = 30.dp
