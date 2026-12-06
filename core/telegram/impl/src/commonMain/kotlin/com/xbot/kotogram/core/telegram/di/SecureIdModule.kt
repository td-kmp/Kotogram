package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.AccountScope
import com.xbot.kotogram.core.telegram.secureid.DefaultSecureIdRepository
import com.xbot.kotogram.core.telegram.secureid.SecureIdRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.scopedOf
import org.koin.dsl.module

internal val secureIdModule = module {
    scope(AccountScope) {
        scopedOf(::DefaultSecureIdRepository) { bind<SecureIdRepository>() }
    }
}
