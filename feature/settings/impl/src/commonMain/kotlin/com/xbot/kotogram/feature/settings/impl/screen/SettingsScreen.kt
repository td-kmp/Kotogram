package com.xbot.kotogram.feature.settings.impl.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.component.LocalNavigationSuite
import com.xbot.kotogram.core.designsystem.component.Text
import com.xbot.kotogram.core.designsystem.component.TopBar
import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.accountviewcontroller_title
import com.xbot.kotogram.core.resources.stringResource

@Composable
internal fun SettingsScreen(modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        topBar = { TopBar(title = { Text(stringResource(Res.string.accountviewcontroller_title)) }) },
        containerColor = KotogramTheme.colors.surface,
        contentWindowInsets = WindowInsets.safeDrawing.union(LocalNavigationSuite.current.insets),
    ) { contentPadding ->
        Box(Modifier.fillMaxSize().padding(contentPadding))
    }
}
