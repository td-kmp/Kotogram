package com.xbot.kotogram.feature.chats.impl.screen.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.component.Text
import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.emptypeer_description
import com.xbot.kotogram.core.resources.stringResource

@Composable
internal fun ChatPlaceholder() {
    Box(Modifier.fillMaxSize().background(KotogramTheme.colors.surface), contentAlignment = Alignment.Center) {
        Text(
            text = stringResource(Res.string.emptypeer_description),
            modifier = Modifier
                .background(KotogramTheme.colors.surfaceContainerHigh, PlaceholderShape)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            color = KotogramTheme.colors.onSurface,
            style = KotogramTheme.typography.bodyMedium,
        )
    }
}

private val PlaceholderShape = RoundedCornerShape(16.dp)
