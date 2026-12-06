package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.AccountScope
import com.xbot.kotogram.core.telegram.privacy.BlockedPeersRepository
import com.xbot.kotogram.core.telegram.privacy.DefaultBlockedPeersRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.scopedOf
import org.koin.dsl.module

internal val privacyModule = module {
    scope(AccountScope) {
        scopedOf(::DefaultBlockedPeersRepository) { bind<BlockedPeersRepository>() }
    }
}
