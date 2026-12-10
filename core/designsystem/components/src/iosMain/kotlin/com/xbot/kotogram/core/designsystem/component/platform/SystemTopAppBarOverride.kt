package com.xbot.kotogram.core.designsystem.component.platform

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.uikit.LocalUIViewController
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.component.Bar
import com.xbot.kotogram.core.designsystem.component.TopAppBarOverride
import com.xbot.kotogram.core.designsystem.component.TopAppBarOverrideScope
import com.xbot.kotogram.core.designsystem.component.TopAppBarStyleScope
import com.xbot.kotogram.core.designsystem.extensions.isDark
import com.xbot.kotogram.core.designsystem.extensions.toUIColor
import com.xbot.kotogram.core.designsystem.extensions.toUIImage
import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreGraphics.CGRectMake
import platform.UIKit.UIImage
import platform.UIKit.UIImageRenderingMode
import kotlin.math.roundToInt

// Adapted from Calf's AdaptiveTopBar on iOS: a UINavigationBar of the controller hosting Compose, its items from the bar's.
internal object SystemTopAppBarOverride : TopAppBarOverride {
    @Composable
    override fun TopAppBarOverrideScope.TopAppBar() {
        Bar(if (scrollBehavior != null) style.containerColor else Color.Unspecified) { SystemHeader() }
    }
}

@OptIn(ExperimentalForeignApi::class)
@Composable
private fun TopAppBarOverrideScope.SystemHeader() {
    val host = LocalUIViewController.current
    val bar = remember { SystemTopAppBar() }
    val titleArea = remember { mutableStateOf<TitleArea?>(null) }
    DisposableEffect(host, bar) {
        host.view.addSubview(bar.view)
        onDispose { bar.view.removeFromSuperview() }
    }
    val currentNavigation by rememberUpdatedState(navigationIcon)
    val currentActions by rememberUpdatedState(actions)
    DisposableEffect(bar) {
        bar.onNavigationClick = { currentNavigation?.takeIf { it.enabled }?.onClick?.invoke() }
        bar.onActionClick = { index -> currentActions.getOrNull(index)?.takeIf { it.enabled }?.onClick?.invoke() }
        bar.onTitleArea = { left, width -> titleArea.value = TitleArea(left, width) }
        onDispose {
            bar.onNavigationClick = null
            bar.onActionClick = null
            bar.onTitleArea = null
        }
    }
    val icons = (listOfNotNull(navigationIcon) + actions).mapNotNull { it.icon }.distinct()
    val images = icons.associateWith { icon -> key(icon) { rememberTemplateImage(icon) } }
    val dark = KotogramTheme.colors.surface.isDark()
    val content = style.contentColor
    val accent = KotogramTheme.colors.primary
    val rightToLeft = LocalLayoutDirection.current == LayoutDirection.Rtl
    SideEffect {
        bar.setAppearance(dark, rightToLeft)
        bar.setItems(navigationIcon, actions, images, content.toUIColor(), accent.toUIColor())
    }
    val density = LocalDensity.current.density
    val measurePolicy = remember(style, titleArea) { SystemHeaderMeasurePolicy(style, titleArea) }
    CompositionLocalProvider(LocalTextStyle provides style.titleTextStyle) {
        Layout(
            content = {
                Box(
                    Modifier.layoutId(SystemHeaderSlot.Bar).onGloballyPositioned { coordinates ->
                        val root = coordinates.findRootCoordinates()
                        val frame = root.localBoundingBoxOf(coordinates, clipBounds = false)
                        val visible = root.localBoundingBoxOf(coordinates, clipBounds = true)
                        bar.setFrame(
                            frame = CGRectMake(
                                (frame.left / density).toDouble(),
                                (frame.top / density).toDouble(),
                                (frame.width / density).toDouble(),
                                (frame.height / density).toDouble(),
                            ),
                            visible = CGRectMake(
                                (visible.left / density).toDouble(),
                                (visible.top / density).toDouble(),
                                (visible.width / density).toDouble(),
                                (visible.height / density).toDouble(),
                            ),
                        )
                    },
                )
                Column(Modifier.layoutId(SystemHeaderSlot.Title), horizontalAlignment = Alignment.CenterHorizontally) {
                    title?.invoke()
                    val subtitle = subtitle
                    if (subtitle != null) {
                        CompositionLocalProvider(LocalTextStyle provides style.subtitleTextStyle, content = subtitle)
                    }
                }
            },
            modifier = rowModifier,
            measurePolicy = measurePolicy,
        )
    }
}

@Composable
private fun rememberTemplateImage(icon: ImageVector): UIImage? {
    val bitmap = rememberIconBitmap(icon, BarIconSize, Color.Black)
    val scale = LocalDensity.current.density
    return remember(bitmap, scale) {
        bitmap.toUIImage(scale)?.imageWithRenderingMode(UIImageRenderingMode.UIImageRenderingModeAlwaysTemplate)
    }
}

private data class TitleArea(
    val left: Double,
    val width: Double,
)

private enum class SystemHeaderSlot {
    Bar,
    Title,
}

// Adapted from UINavigationBar's title: centred on the bar while it fits between the items, else kept between them.
private class SystemHeaderMeasurePolicy(
    private val style: TopAppBarStyleScope,
    private val titleArea: MutableState<TitleArea?>,
) : MeasurePolicy {
    override fun MeasureScope.measure(
        measurables: List<Measurable>,
        constraints: Constraints,
    ): MeasureResult {
        val width = constraints.maxWidth
        val area = titleArea.value
        val areaLeft = area?.let { (it.left * density).roundToInt() } ?: 0
        val areaWidth = area?.let { (it.width * density).roundToInt() } ?: width
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val title = measurables.first { it.layoutId == SystemHeaderSlot.Title }
            .measure(loose.copy(maxWidth = areaWidth.coerceIn(0, width)))
        val height = constraints.constrainHeight(maxOf(style.minHeight.roundToPx(), title.height))
        val band = minOf(style.contentHeight.roundToPx(), height)
        val bar = measurables.first { it.layoutId == SystemHeaderSlot.Bar }.measure(Constraints.fixed(width, band))
        return layout(width, height) {
            bar.place(0, 0)
            val centred = (width - title.width) / 2
            val left = centred.coerceIn(areaLeft, (areaLeft + areaWidth - title.width).coerceAtLeast(areaLeft))
            title.place(left, (band - title.height) / 2)
        }
    }
}

private val BarIconSize = 24.dp
