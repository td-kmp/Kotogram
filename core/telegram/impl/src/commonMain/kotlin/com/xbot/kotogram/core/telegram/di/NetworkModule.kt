package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.AppCoroutineScope
import com.xbot.kotogram.core.telegram.ApplicationBindings
import com.xbot.kotogram.core.telegram.account.AccountScope
import com.xbot.kotogram.core.telegram.account.AppStorage
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.account.TdlibOptions
import com.xbot.kotogram.core.telegram.network.AccountPresenceManager
import com.xbot.kotogram.core.telegram.network.DefaultNetworkRepository
import com.xbot.kotogram.core.telegram.network.DefaultProxyRepository
import com.xbot.kotogram.core.telegram.network.DefaultSharedWakeupManager
import com.xbot.kotogram.core.telegram.network.ManagedAccountTasks
import com.xbot.kotogram.core.telegram.network.ManagedNetworkType
import com.xbot.kotogram.core.telegram.network.ManagedProxySettings
import com.xbot.kotogram.core.telegram.network.ManagedWebProxyCarriers
import com.xbot.kotogram.core.telegram.network.NetworkRepository
import com.xbot.kotogram.core.telegram.network.NetworkTypeManager
import com.xbot.kotogram.core.telegram.network.ProxyRepository
import com.xbot.kotogram.core.telegram.network.SharedWakeupManager
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.scopedOf
import org.koin.dsl.bind
import org.koin.dsl.module

internal val networkModule = module {
    single {
        DefaultSharedWakeupManager(appScope = get(AppCoroutineScope), bindings = get(), accountManager = get())
    } bind SharedWakeupManager::class
    single { NetworkTypeManager(appScope = get(AppCoroutineScope), monitor = platformNetworkTypes()) }
    single(createdAtStart = true) {
        DefaultProxyRepository(
            appScope = get(AppCoroutineScope),
            preferences = get<AppStorage>().preferences,
            appClient = get(),
            areProxiesSupported = platformSupportsProxies,
            webProxyCarrierHost = get<ApplicationBindings>().webProxyCarrierHost,
        )
    } bind ProxyRepository::class
    scope(AccountScope) {
        scopedOf(::DefaultNetworkRepository) {
            bind<NetworkRepository>()
            bind<ManagedOperation>()
        }
        scopedOf(::ManagedNetworkType) { bind<ManagedOperation>() }
        scopedOf(::ManagedAccountTasks) { bind<ManagedOperation>() }
        scopedOf(::ManagedProxySettings) { bind<ManagedOperation>() }
        scopedOf(::ManagedWebProxyCarriers) { bind<ManagedOperation>() }
        scopedOf(::AccountPresenceManager) { bind<TdlibOptions>() }
    }
}
