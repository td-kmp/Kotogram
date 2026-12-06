package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.AccountScope
import com.xbot.kotogram.core.telegram.notices.DefaultNoticesRepository
import com.xbot.kotogram.core.telegram.notices.NoticesRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.scopedOf
import org.koin.dsl.module

internal val noticesModule = module {
    scope(AccountScope) {
        scopedOf(::DefaultNoticesRepository) { bind<NoticesRepository>() }
    }
}
