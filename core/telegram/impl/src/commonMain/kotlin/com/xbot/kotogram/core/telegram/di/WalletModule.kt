package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.AccountScope
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.wallet.DefaultTonConnectRepository
import com.xbot.kotogram.core.telegram.wallet.DefaultWalletRepository
import com.xbot.kotogram.core.telegram.wallet.TonConnectRepository
import com.xbot.kotogram.core.telegram.wallet.WalletRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.scopedOf
import org.koin.dsl.module

internal val walletModule = module {
    scope(AccountScope) {
        scopedOf(::DefaultWalletRepository) { bind<WalletRepository>() }
        scopedOf(::DefaultTonConnectRepository) {
            bind<TonConnectRepository>()
            bind<ManagedOperation>()
        }
    }
}
