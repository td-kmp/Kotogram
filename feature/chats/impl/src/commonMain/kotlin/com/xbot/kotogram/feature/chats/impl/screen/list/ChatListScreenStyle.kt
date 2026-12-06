package com.xbot.kotogram.feature.chats.impl.screen.list

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.component.ButtonStyle
import com.xbot.kotogram.core.designsystem.component.ProgressIndicatorStyle
import com.xbot.kotogram.core.designsystem.component.TopBarStyle
import com.xbot.kotogram.core.designsystem.component.then
import com.xbot.kotogram.core.designsystem.style.AdaptiveStyleScope
import com.xbot.kotogram.core.designsystem.style.ComponentStyle
import com.xbot.kotogram.core.designsystem.style.DefaultStyleResolver
import com.xbot.kotogram.core.designsystem.style.MediaQueryInfo
import com.xbot.kotogram.core.designsystem.style.StyleResolver

@Suppress("MagicNumber")
internal fun interface ChatListScreenStyle : ComponentStyle<ChatListScreenStyleScope> {
    companion object : ChatListScreenStyle {
        override fun ChatListScreenStyleScope.applyStyle() {}

        val Default = ChatListScreenStyle {
            previewEmojiSize(18.dp)
            tabEmojiSize(20.dp)
            tabBadgePadding(5.dp)
            tabsColor(theme.colors.surfaceContainerHigh)
            selectedTabColor(theme.colors.surfaceContainerHighest)
            tabBadgeColor(theme.colors.primary)
            tabMutedBadgeColor(theme.colors.outline)
            tabTextStyle(theme.typography.bodyLarge.merge(color = theme.colors.onSurface))
            tabBadgeTextStyle(theme.typography.labelMedium.merge(color = Color.White))
            connectionIndicatorGap(4.dp)
            connectionIndicatorStyle(
                ProgressIndicatorStyle {
                    size(20.dp)
                    color(
                        if (theme.colors.surface.luminance() < 0.5f) {
                            theme.colors.onSurface
                        } else {
                            theme.colors.onSurfaceVariant
                        },
                    )
                },
            )
            barStyle(
                TopBarStyle {
                    horizontalPadding(16.dp)
                    laptop { centeredTitle(false) }
                },
            )
            editButtonStyle(
                ButtonStyle {
                    minHeight(44.dp)
                    contentPadding(PaddingValues(horizontal = 14.dp))
                    containerColor(theme.colors.surfaceContainerHigh)
                    contentColor(theme.colors.onSurface)
                    textStyle(theme.typography.bodyLarge)
                },
            )
        }

        val Adaptive = Default then ChatListScreenStyle {
            laptop {
                previewEmojiSize(16.dp)
                tabEmojiSize(16.dp)
                tabBadgePadding(4.dp)
                connectionIndicatorGap(6.dp)
                connectionIndicatorStyle(connectionIndicatorStyle then ProgressIndicatorStyle { size(16.dp) })
            }
        }
    }
}

internal infix fun ChatListScreenStyle.then(other: ChatListScreenStyle): ChatListScreenStyle = when {
    other === ChatListScreenStyle -> this

    this === ChatListScreenStyle -> other

    else -> ChatListScreenStyle {
        with(this@then) { applyStyle() }
        with(other) { applyStyle() }
    }
}

@Suppress("TooManyFunctions")
internal class ChatListScreenStyleScope(
    val theme: KotogramTheme.Values,
    override val mediaQueryInfo: MediaQueryInfo,
) : AdaptiveStyleScope<ChatListScreenStyleScope>,
    StyleResolver by DefaultStyleResolver() {

    var previewEmojiSize: Dp = Dp.Unspecified
        private set

    var tabEmojiSize: Dp = Dp.Unspecified
        private set

    var tabBadgePadding: Dp = Dp.Unspecified
        private set

    var tabsColor: Color = Color.Unspecified
        private set

    var selectedTabColor: Color = Color.Unspecified
        private set

    var tabBadgeColor: Color = Color.Unspecified
        private set

    var tabMutedBadgeColor: Color = Color.Unspecified
        private set

    var tabTextStyle: TextStyle = TextStyle.Default
        private set

    var tabBadgeTextStyle: TextStyle = TextStyle.Default
        private set

    var connectionIndicatorGap: Dp = Dp.Unspecified
        private set

    var connectionIndicatorStyle: ProgressIndicatorStyle = ProgressIndicatorStyle
        private set

    var barStyle: TopBarStyle = TopBarStyle
        private set

    var editButtonStyle: ButtonStyle = ButtonStyle
        private set

    fun previewEmojiSize(size: Dp) {
        previewEmojiSize = size
    }

    fun tabEmojiSize(size: Dp) {
        tabEmojiSize = size
    }

    fun tabBadgePadding(space: Dp) {
        tabBadgePadding = space
    }

    fun tabsColor(color: Color) {
        tabsColor = color
    }

    fun selectedTabColor(color: Color) {
        selectedTabColor = color
    }

    fun tabBadgeColor(color: Color) {
        tabBadgeColor = color
    }

    fun tabMutedBadgeColor(color: Color) {
        tabMutedBadgeColor = color
    }

    fun tabTextStyle(style: TextStyle) {
        tabTextStyle = style
    }

    fun tabBadgeTextStyle(style: TextStyle) {
        tabBadgeTextStyle = style
    }

    fun connectionIndicatorGap(gap: Dp) {
        connectionIndicatorGap = gap
    }

    fun connectionIndicatorStyle(style: ProgressIndicatorStyle) {
        connectionIndicatorStyle = style
    }

    fun barStyle(style: TopBarStyle) {
        barStyle = style
    }

    fun editButtonStyle(style: ButtonStyle) {
        editButtonStyle = style
    }
}
