package com.xbot.kotogram.core.designsystem.component.platform

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.uikit.LocalUIViewController
import androidx.compose.ui.unit.dp
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.component.LocalNavigationSuite
import com.xbot.kotogram.core.designsystem.component.NavigationSuiteInfo
import com.xbot.kotogram.core.designsystem.component.NavigationSuiteOverride
import com.xbot.kotogram.core.designsystem.component.NavigationSuiteOverrideScope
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
internal object SystemTabBarOverride : NavigationSuiteOverride {
    @OptIn(ExperimentalForeignApi::class)
    @Composable
    override fun NavigationSuiteOverrideScope.NavigationSuiteScaffold() {
        val host = LocalUIViewController.current
        val bar = remember { SystemTabBar() }
        val density = LocalDensity.current.density
        var insets by remember { mutableStateOf(WindowInsets(0)) }
        var showsChildren by remember { mutableStateOf(false) }
        DisposableEffect(host, bar) {
            host.addChildViewController(bar.controller)
            bar.view.setFrame(host.view.bounds)
            bar.view.autoresizingMask = UIViewAutoresizingFlexibleWidth or UIViewAutoresizingFlexibleHeight
            bar.controller.view.setFrame(bar.view.bounds)
            bar.controller.view.autoresizingMask = UIViewAutoresizingFlexibleWidth or UIViewAutoresizingFlexibleHeight
            host.view.addSubview(bar.view)
            bar.controller.didMoveToParentViewController(host)
            bar.onLayoutChange = {
                insets = bar.contentInsets(host.view).useContents {
                    WindowInsets(
                        left = (left * density).roundToInt(),
                        top = (top * density).roundToInt(),
                        right = (right * density).roundToInt(),
                        bottom = (bottom * density).roundToInt(),
                    )
                }
                showsChildren = bar.showsChildren
            }
            onDispose {
                bar.onLayoutChange = null
                bar.controller.willMoveToParentViewController(null)
                bar.view.removeFromSuperview()
                bar.controller.removeFromParentViewController()
            }
        }
        val currentOnSelect by rememberUpdatedState(onSelect)
        val currentOnSelectChild by rememberUpdatedState(onSelectChild)
        val currentSearch by rememberUpdatedState(search)
        DisposableEffect(bar) {
            bar.onSelect = { currentOnSelect(it) }
            bar.onSelectChild = { currentOnSelectChild(it) }
            bar.onQueryChange = { text ->
                val query = currentSearch?.query
                if (query != null && query.text.toString() != text) query.edit { replace(0, length, text) }
            }
            onDispose {
                bar.onSelect = null
                bar.onSelectChild = null
                bar.onQueryChange = null
            }
        }
        val images = (items + items.flatMap { it.children }).map { it.icon }.distinct().associateWith { icon ->
            key(icon) { rememberTemplateImage(icon) }
        }
        val dark = KotogramTheme.colors.surface.isDark()
        val tint = KotogramTheme.colors.primary
        val query = search?.query?.text?.toString()
        SideEffect {
            bar.setAppearance(dark, tint.toUIColor())
            bar.setItems(items, images, search?.key, search?.placeholder)
            bar.select(selected)
            if (query != null) bar.setQuery(query)
            bar.setVisible(visible && (atRoot || bar.isPad))
        }
        val info = remember(insets, showsChildren, search) { NavigationSuiteInfo(insets, showsChildren, search) }
        Box(modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalNavigationSuite provides info, content = content)
        }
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
