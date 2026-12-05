@file:OptIn(ExperimentalFoundationStyleApi::class)

package com.xbot.kotogram.core.designsystem.component

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.style.CustomStyle
import androidx.compose.foundation.style.ExperimentalFoundationStyleApi
import androidx.compose.foundation.style.NestedStyleKey
import androidx.compose.foundation.style.NestedStyleProviderStyleScope
import androidx.compose.foundation.style.Style
import androidx.compose.foundation.style.StyleScope
import androidx.compose.foundation.style.contentColor
import androidx.compose.foundation.style.pressed
import androidx.compose.foundation.style.toCommonStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.xbot.kotogram.core.designsystem.style.theme
import com.xbot.kotogram.core.designsystem.style.then

data class FastScrollerSection(
    val title: String,
    val index: Int,
)

@Composable
fun FastScroller(
    state: LazyListState,
    sections: List<FastScrollerSection>,
    modifier: Modifier = Modifier,
    style: FastScrollerStyle = FastScrollerStyle,
) {
    with(LocalFastScrollerOverride.current) {
        FastScrollerOverrideScope(state, sections, modifier, style).FastScroller()
    }
}

internal interface FastScrollerOverride {
    @Composable
    fun FastScrollerOverrideScope.FastScroller()
}

internal class FastScrollerOverrideScope(
    val state: LazyListState,
    val sections: List<FastScrollerSection>,
    val modifier: Modifier,
    val style: FastScrollerStyle,
)

internal object DefaultFastScrollerOverride : FastScrollerOverride {
    @Composable
    override fun FastScrollerOverrideScope.FastScroller() {
        ScrollThumb(state, sections, style, modifier)
    }
}

internal val LocalFastScrollerOverride: ProvidableCompositionLocal<FastScrollerOverride> =
    staticCompositionLocalOf { DefaultFastScrollerOverride }

fun interface FastScrollerStyle : CustomStyle<FastScrollerStyleScope> {
    companion object : FastScrollerStyle {
        override fun FastScrollerStyleScope.applyStyle() {}

        val Default = ScrollIndicatorStyle.Default then FastScrollerStyle {
            pressed { indicatorColor(theme.colors.primary) }
            bubble {
                shape(RoundedCornerShape(topStart = 44.dp, topEnd = 44.dp, bottomEnd = 0.dp, bottomStart = 44.dp))
                background(theme.colors.primary)
                contentColor(theme.colors.onPrimary)
            }
        }
    }
}

interface FastScrollerStyleScope :
    ScrollIndicatorStyleScope,
    NestedStyleProviderStyleScope {
    fun bubble(style: Style) = provideNestedStyle(BubbleSlot, style.toCommonStyle())
}

internal class FastScrollerStyleScopeImpl(
    style: StyleScope,
    nested: NestedStyleProviderStyleScope,
) : StyleScope by style,
    NestedStyleProviderStyleScope by nested,
    FastScrollerStyleScope

internal val BubbleSlot = NestedStyleKey("FastScroller.Bubble")
