package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.AccountScope
import com.xbot.kotogram.core.telegram.themes.DefaultThemesRepository
import com.xbot.kotogram.core.telegram.themes.ThemesRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.scopedOf
import org.koin.dsl.module

internal val themesModule = module {
    scope(AccountScope) {
        scopedOf(::DefaultThemesRepository) { bind<ThemesRepository>() }
    }
}
