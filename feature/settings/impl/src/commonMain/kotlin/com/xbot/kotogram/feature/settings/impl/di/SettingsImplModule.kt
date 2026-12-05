package com.xbot.kotogram.feature.settings.impl.di

import com.xbot.kotogram.core.designsystem.component.NavigationSuiteDestination
import com.xbot.kotogram.core.navigation.NavKey
import com.xbot.kotogram.core.navigation.polymorphic
import com.xbot.kotogram.core.telegram.account.AccountScope
import com.xbot.kotogram.feature.settings.api.SettingsRoute
import com.xbot.kotogram.feature.settings.impl.navigation.SettingsDestination
import com.xbot.kotogram.feature.settings.impl.screen.SettingsScreen
import kotlinx.serialization.modules.subclass
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.dsl.navigation3.navigation

@OptIn(KoinExperimentalAPI::class)
val settingsImplModule = module {
    polymorphic<NavKey> {
        subclass(SettingsRoute::class)
    }

    navigation<SettingsRoute> {
        SettingsScreen()
    }

    scope(AccountScope) {
        scoped { SettingsDestination() } bind NavigationSuiteDestination::class
    }
}
