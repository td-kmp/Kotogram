@file:OptIn(ExperimentalFoundationStyleApi::class)

package com.xbot.kotogram.core.designsystem.style

import androidx.compose.foundation.style.CommonStyle
import androidx.compose.foundation.style.CommonStyleScope
import androidx.compose.foundation.style.CustomStyle
import androidx.compose.foundation.style.CustomStyleScope
import androidx.compose.foundation.style.ExperimentalFoundationStyleApi
import androidx.compose.foundation.style.MutableStyleState
import androidx.compose.foundation.style.NestedStyleKey
import androidx.compose.foundation.style.NestedStyleProviderStyleScope
import androidx.compose.foundation.style.ProvidableStyleProperty
import androidx.compose.foundation.style.Style
import androidx.compose.foundation.style.StyleResolver
import androidx.compose.foundation.style.StyleScope
import androidx.compose.foundation.style.StyleState
import androidx.compose.foundation.style.styleResolver
import androidx.compose.foundation.style.styleable
import androidx.compose.foundation.style.toCommonStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.LocalKotogramTheme

val CustomStyleScope.theme: KotogramTheme.Values
    get() = LocalKotogramTheme.currentValue

fun CustomStyleScope.laptop(block: () -> Unit) {
    if (LocalMediaQueryInfo.currentValue.isLaptop) block()
}

infix fun <S : CustomStyleScope> CustomStyle<S>.then(other: CustomStyle<S>): CustomStyle<S> = if (other === this) {
    this
} else {
    CustomStyle {
        with(this@then) { applyStyle() }
        with(other) { applyStyle() }
    }
}

// Workaround: foundation's own style properties are internal, so a component's scope wraps the StyleScope that Style.toCommonStyle makes.
fun <S : CustomStyleScope> CustomStyle<S>.toCommonStyle(scope: (StyleScope) -> S): CommonStyle {
    val custom = this
    return Style { with(custom) { scope(this@Style).applyStyle() } }.toCommonStyle()
}

@Composable
fun <S : CustomStyleScope> rememberStyleResolver(
    default: CustomStyle<S>,
    style: CustomStyle<S>,
    scope: (StyleScope) -> S,
    state: StyleState = remember { MutableStyleState(null) },
): StyleResolver {
    val theme = KotogramTheme.values
    val mediaQueryInfo = mediaQueryInfo()
    return remember(default, style, state, theme, mediaQueryInfo) {
        StyleResolver((default then style).toCommonStyle(scope), state)
    }
}

class StyleResolvers internal constructor(
    val properties: StyleResolver,
    val nestedStyles: StyleResolver,
)

// Workaround: foundation 1.13.0 drops a style's properties once it provides a nested style (aosp/4443804, unmerged), so they resolve apart.
@Composable
fun <S : CustomStyleScope> rememberStyleResolvers(
    default: CustomStyle<S>,
    style: CustomStyle<S>,
    scope: (StyleScope, NestedStyleProviderStyleScope) -> S,
    state: StyleState,
): StyleResolvers {
    val theme = KotogramTheme.values
    val mediaQueryInfo = mediaQueryInfo()
    return remember(default, style, state, theme, mediaQueryInfo) {
        val common = (default then style).toNestingCommonStyle(scope)
        StyleResolvers(
            properties = StyleResolver(common.filtered(nestedStyles = false), state),
            nestedStyles = StyleResolver(common.filtered(nestedStyles = true), state),
        )
    }
}

fun Modifier.styleResolvers(resolvers: StyleResolvers): Modifier =
    styleResolver(resolvers.nestedStyles).styleResolver(resolvers.properties)

fun Modifier.styleable(resolvers: StyleResolvers): Modifier =
    styleResolver(resolvers.nestedStyles).styleable(resolvers.properties)

@Composable
fun rememberNestedStyleResolver(
    key: NestedStyleKey,
    state: StyleState,
): StyleResolver = remember(key, state) { StyleResolver(NestedStyleSlot(key), state) }

// Workaround: the StyleScope that Style.toCommonStyle makes is a CommonStyleScope too, which nested styles need, though StyleScope doesn't say so.
private fun <S : CustomStyleScope> CustomStyle<S>.toNestingCommonStyle(
    scope: (StyleScope, NestedStyleProviderStyleScope) -> S,
): CommonStyle {
    val custom = this
    return Style {
        with(custom) { scope(this@Style, this@Style as NestedStyleProviderStyleScope).applyStyle() }
    }.toCommonStyle()
}

private fun CommonStyle.filtered(nestedStyles: Boolean): CommonStyle {
    val style = this
    return CommonStyle { with(style) { FilteredStyleScope(this@CommonStyle, nestedStyles).applyStyle() } }
}

private class FilteredStyleScope(
    private val collector: CommonStyleScope,
    private val nestedStyles: Boolean,
) : CommonStyleScope by collector {
    override fun <T> ProvidableStyleProperty<T>.provide(value: T) {
        if (!nestedStyles) collector.run { this@provide.provide(value) }
    }

    override fun provideNestedStyle(
        key: NestedStyleKey,
        style: CommonStyle,
    ) {
        if (!nestedStyles) return
        val slot = NestedStyleSlot.applying
        if (slot == null || slot.collector !== collector || slot.key == key) collector.provideNestedStyle(key, style)
    }
}

// Workaround: a slot's collector must not record its siblings' keys (aosp/4443804), so the slot being applied is known here.
private class NestedStyleSlot(
    val key: NestedStyleKey,
) : CommonStyle {
    var collector: CommonStyleScope? = null

    override fun CommonStyleScope.applyStyle() {
        val previous = applying
        collector = this
        applying = this@NestedStyleSlot
        try {
            applyNestedStyle(key)
        } finally {
            applying = previous
        }
    }

    companion object {
        var applying: NestedStyleSlot? = null
    }
}
