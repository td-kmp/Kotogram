package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.AccountScope
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.account.UnauthorizedAccountScope
import com.xbot.kotogram.core.telegram.auth.AuthRepository
import com.xbot.kotogram.core.telegram.auth.DefaultAuthRepository
import com.xbot.kotogram.core.telegram.auth.DefaultUnauthorizedAuthRepository
import com.xbot.kotogram.core.telegram.auth.GeneratedPhotos
import com.xbot.kotogram.core.telegram.auth.UnauthorizedAuthRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.scopedOf
import org.koin.dsl.module

internal val authModule = module {
    scope(UnauthorizedAccountScope) {
        scopedOf(::GeneratedPhotos) { bind<ManagedOperation>() }
        scopedOf(::DefaultUnauthorizedAuthRepository) { bind<UnauthorizedAuthRepository>() }
    }
    scope(AccountScope) {
        scopedOf(::DefaultAuthRepository) { bind<AuthRepository>() }
    }
}
