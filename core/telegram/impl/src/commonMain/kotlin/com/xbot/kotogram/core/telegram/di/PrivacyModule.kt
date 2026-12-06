package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.AccountScope
import com.xbot.kotogram.core.telegram.privacy.ActiveSessionsRepository
import com.xbot.kotogram.core.telegram.privacy.BlockedPeersRepository
import com.xbot.kotogram.core.telegram.privacy.DefaultActiveSessionsRepository
import com.xbot.kotogram.core.telegram.privacy.DefaultBlockedPeersRepository
import com.xbot.kotogram.core.telegram.privacy.DefaultPrivacyRepository
import com.xbot.kotogram.core.telegram.privacy.DefaultWebSessionsRepository
import com.xbot.kotogram.core.telegram.privacy.PrivacyRepository
import com.xbot.kotogram.core.telegram.privacy.WebSessionsRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.scopedOf
import org.koin.dsl.module

internal val privacyModule = module {
    scope(AccountScope) {
        scopedOf(::DefaultBlockedPeersRepository) { bind<BlockedPeersRepository>() }
        scopedOf(::DefaultPrivacyRepository) { bind<PrivacyRepository>() }
        scopedOf(::DefaultActiveSessionsRepository) { bind<ActiveSessionsRepository>() }
        scopedOf(::DefaultWebSessionsRepository) { bind<WebSessionsRepository>() }
    }
}
