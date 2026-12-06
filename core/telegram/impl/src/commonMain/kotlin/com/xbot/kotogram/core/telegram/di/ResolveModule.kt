package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.AccountScope
import com.xbot.kotogram.core.telegram.resolve.DefaultResolveRepository
import com.xbot.kotogram.core.telegram.resolve.ResolveRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.scopedOf
import org.koin.dsl.module

internal val resolveModule = module {
    scope(AccountScope) {
        scopedOf(::DefaultResolveRepository) { bind<ResolveRepository>() }
    }
}
