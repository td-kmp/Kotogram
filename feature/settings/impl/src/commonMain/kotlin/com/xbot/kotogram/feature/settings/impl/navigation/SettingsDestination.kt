package com.xbot.kotogram.feature.settings.impl.navigation

import androidx.compose.runtime.Composable
import com.xbot.kotogram.core.designsystem.component.NavigationSuiteDestination
import com.xbot.kotogram.core.designsystem.component.NavigationSuiteItem
import com.xbot.kotogram.core.designsystem.icon.KotogramIcons
import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.accountviewcontroller_title
import com.xbot.kotogram.core.resources.stringResource
import com.xbot.kotogram.feature.settings.api.SettingsRoute

internal class SettingsDestination : NavigationSuiteDestination {
    override val key: Any = SettingsRoute

    @Composable
    override fun item(): NavigationSuiteItem =
        NavigationSuiteItem(key, stringResource(Res.string.accountviewcontroller_title), KotogramIcons.TabSettings)
}
