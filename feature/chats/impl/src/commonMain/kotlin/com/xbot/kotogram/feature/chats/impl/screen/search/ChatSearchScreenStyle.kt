package com.xbot.kotogram.feature.chats.impl.screen.search

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.style.AdaptiveStyleScope
import com.xbot.kotogram.core.designsystem.style.ComponentStyle
import com.xbot.kotogram.core.designsystem.style.DefaultStyleResolver
import com.xbot.kotogram.core.designsystem.style.MediaQueryInfo
import com.xbot.kotogram.core.designsystem.style.StyleResolver

@Suppress("MagicNumber")
internal fun interface ChatSearchScreenStyle : ComponentStyle<ChatSearchScreenStyleScope> {
    companion object : ChatSearchScreenStyle {
        override fun ChatSearchScreenStyleScope.applyStyle() {}

        val Default = ChatSearchScreenStyle {
            fieldPadding(PaddingValues(horizontal = 16.dp, vertical = 8.dp))
            sectionHeaderTextStyle(theme.typography.labelLarge.merge(color = theme.colors.onSurfaceVariant))
        }

        val Adaptive = Default then ChatSearchScreenStyle {
            laptop {
                fieldPadding(PaddingValues(horizontal = 8.dp, vertical = 12.dp))
            }
        }
    }
}

internal infix fun ChatSearchScreenStyle.then(other: ChatSearchScreenStyle): ChatSearchScreenStyle = when {
    other === ChatSearchScreenStyle -> this

    this === ChatSearchScreenStyle -> other

    else -> ChatSearchScreenStyle {
        with(this@then) { applyStyle() }
        with(other) { applyStyle() }
    }
}

internal class ChatSearchScreenStyleScope(
    val theme: KotogramTheme.Values,
    override val mediaQueryInfo: MediaQueryInfo,
) : AdaptiveStyleScope<ChatSearchScreenStyleScope>,
    StyleResolver by DefaultStyleResolver() {

    var fieldPadding: PaddingValues = PaddingValues()
        private set

    var sectionHeaderTextStyle: TextStyle = TextStyle.Default
        private set

    fun fieldPadding(padding: PaddingValues) {
        fieldPadding = padding
    }

    fun sectionHeaderTextStyle(style: TextStyle) {
        sectionHeaderTextStyle = style
    }
}
