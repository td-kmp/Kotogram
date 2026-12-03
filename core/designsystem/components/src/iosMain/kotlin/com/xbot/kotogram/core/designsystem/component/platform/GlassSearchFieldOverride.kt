package com.xbot.kotogram.core.designsystem.component.platform

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.component.SearchFieldOverride
import com.xbot.kotogram.core.designsystem.component.SearchFieldOverrideScope
import com.xbot.kotogram.core.designsystem.extensions.appleWeight
import com.xbot.kotogram.core.designsystem.extensions.isDark
import com.xbot.kotogram.core.designsystem.extensions.toUIColor
import platform.UIKit.UIFont

internal object GlassSearchFieldOverride : SearchFieldOverride {
    @Composable
    override fun SearchFieldOverrideScope.SearchField() {
        val currentState by rememberUpdatedState(state)
        val searchView = remember { GlassSearchView { currentState.setTextAndPlaceCursorAtEnd(it) } }
        val text = state.text.toString()
        val textStyle = style.textStyle
        val fontSize = with(LocalDensity.current) { textStyle.fontSize.toDp().value.toDouble() }
        val font = UIFont.systemFontOfSize(fontSize, textStyle.fontWeight.appleWeight())
        val textColor = textStyle.color.toUIColor()
        val placeholderColor = style.placeholderColor.toUIColor()
        val iconColor = style.iconColor.toUIColor()
        val tintColor = style.cursorColor.toUIColor()
        val dark = KotogramTheme.colors.surface.isDark()
        OverlayView(
            factory = { searchView.root },
            modifier = modifier
                .height(style.height)
                .onFocusChanged { searchView.setFocused(it.isFocused) }
                .focusTarget(),
            update = { view ->
                searchView.onCancel = onCancel
                searchView.update(text, placeholder, font, textColor, placeholderColor, iconColor, tintColor)
                view.overrideUserInterfaceStyle = interfaceStyle(dark)
            },
            properties = GlassProperties,
        )
    }
}
