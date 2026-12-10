package com.xbot.kotogram.core.designsystem.component

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.style.AdaptiveStyleScope
import com.xbot.kotogram.core.designsystem.style.ComponentStyle
import com.xbot.kotogram.core.designsystem.style.DefaultStyleResolver
import com.xbot.kotogram.core.designsystem.style.MediaQueryInfo
import com.xbot.kotogram.core.designsystem.style.StyleResolver
import com.xbot.kotogram.core.designsystem.style.rememberStyle
import androidx.compose.material3.CircularProgressIndicator as MaterialCircularProgressIndicator

@Composable
fun ProgressIndicator(
    modifier: Modifier = Modifier,
    style: ProgressIndicatorStyle = ProgressIndicatorStyle,
) {
    @Suppress("NAME_SHADOWING")
    val style = rememberStyle(::ProgressIndicatorStyleScope, ProgressIndicatorStyle.Default then style)
    with(LocalProgressIndicatorOverride.current) {
        ProgressIndicatorOverrideScope(modifier.size(style.size), style).ProgressIndicator()
    }
}

@Composable
fun CircularProgressIndicator(
    modifier: Modifier = Modifier,
    style: ProgressIndicatorStyle = ProgressIndicatorStyle,
) {
    @Suppress("NAME_SHADOWING")
    val style = rememberStyle(::ProgressIndicatorStyleScope, ProgressIndicatorStyle.Default then style)
    with(DefaultProgressIndicatorOverride) {
        ProgressIndicatorOverrideScope(modifier.size(style.size), style).ProgressIndicator()
    }
}

internal interface ProgressIndicatorOverride {
    @Composable
    fun ProgressIndicatorOverrideScope.ProgressIndicator()
}

internal class ProgressIndicatorOverrideScope(
    val modifier: Modifier,
    val style: ProgressIndicatorStyleScope,
)

internal object DefaultProgressIndicatorOverride : ProgressIndicatorOverride {
    @Composable
    override fun ProgressIndicatorOverrideScope.ProgressIndicator() {
        MaterialCircularProgressIndicator(modifier = modifier, color = style.color, strokeWidth = style.strokeWidth)
    }
}

internal val LocalProgressIndicatorOverride: ProvidableCompositionLocal<ProgressIndicatorOverride> =
    staticCompositionLocalOf { DefaultProgressIndicatorOverride }

@Suppress("MagicNumber")
fun interface ProgressIndicatorStyle : ComponentStyle<ProgressIndicatorStyleScope> {
    companion object : ProgressIndicatorStyle {
        override fun ProgressIndicatorStyleScope.applyStyle() {}

        val Default = ProgressIndicatorStyle {
            size(20.dp)
            strokeWidth(2.dp)
            color(theme.colors.primary)
        }
    }
}

infix fun ProgressIndicatorStyle.then(other: ProgressIndicatorStyle): ProgressIndicatorStyle = when {
    other === ProgressIndicatorStyle -> this

    this === ProgressIndicatorStyle -> other

    else -> ProgressIndicatorStyle {
        with(this@then) { applyStyle() }
        with(other) { applyStyle() }
    }
}

class ProgressIndicatorStyleScope(
    val theme: KotogramTheme.Values,
    override val mediaQueryInfo: MediaQueryInfo,
) : AdaptiveStyleScope<ProgressIndicatorStyleScope>,
    StyleResolver by DefaultStyleResolver() {

    var size: Dp = Dp.Unspecified
        private set

    var strokeWidth: Dp = Dp.Unspecified
        private set

    var color: Color = Color.Unspecified
        private set

    fun size(size: Dp) {
        this.size = size
    }

    fun strokeWidth(width: Dp) {
        strokeWidth = width
    }

    fun color(color: Color) {
        this.color = color
    }
}
