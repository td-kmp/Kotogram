package com.xbot.kotogram.core.telegram.di

import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import com.xbot.kotogram.core.telegram.AppCoroutineScope
import com.xbot.kotogram.core.telegram.account.AccountDataRepository
import com.xbot.kotogram.core.telegram.account.AccountDirectories
import com.xbot.kotogram.core.telegram.account.AccountLoggedOut
import com.xbot.kotogram.core.telegram.account.AccountManager
import com.xbot.kotogram.core.telegram.account.AccountRecords
import com.xbot.kotogram.core.telegram.account.AccountRepository
import com.xbot.kotogram.core.telegram.account.AccountScope
import com.xbot.kotogram.core.telegram.account.AppClient
import com.xbot.kotogram.core.telegram.account.AppStorage
import com.xbot.kotogram.core.telegram.account.DefaultAccountDataRepository
import com.xbot.kotogram.core.telegram.account.DefaultAppClient
import com.xbot.kotogram.core.telegram.account.DeviceEncryptionKey
import com.xbot.kotogram.core.telegram.account.FutureLoginTokens
import com.xbot.kotogram.core.telegram.account.ManagedCleanupAccounts
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.account.SelfUserOptions
import com.xbot.kotogram.core.telegram.account.SharedAccountContext
import com.xbot.kotogram.core.telegram.account.TdlibInstances
import com.xbot.kotogram.core.telegram.account.UnauthorizedAccountScope
import com.xbot.kotogram.core.telegram.account.UnusedAccountDirectories
import com.xbot.kotogram.core.telegram.store.AccountStore
import io.xbot.tdlib.TdLib
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.scopedOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

internal val accountModule = module {
    single(AppCoroutineScope) { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
    single<TdLib> { platformTdLib() }
    single(TelegramDataDirectory) { platformDataDirectory() }
    single { platformInitializationArguments() }
    single<AccountDirectories> { platformAccountDirectories() }
    single<DeviceEncryptionKey> { platformDeviceEncryptionKey() }
    single {
        AccountManager(
            DataStoreFactory.create(
                storage = platformAccountRecordsStorage(),
                corruptionHandler = ReplaceFileCorruptionHandler { AccountRecords() },
            ),
        )
    }
    single { AppStorage(tdlibDirectory = get(TelegramDataDirectory), preferences = platformAppPreferences()) }
    single {
        TdlibInstances(
            appScope = get(AppCoroutineScope),
            tdLib = get(),
            arguments = get(),
            directories = get(),
            encryptionKey = get(),
            koin = getKoin(),
            accountGraphs = get(),
        )
    }
    single {
        ManagedCleanupAccounts(
            appScope = get(AppCoroutineScope),
            accountManager = get(),
            instances = get(),
            directories = get(),
        )
    }
    singleOf(::UnusedAccountDirectories)
    single {
        SharedAccountContext(
            appScope = get(AppCoroutineScope),
            tdLib = get(),
            accountManager = get(),
            instances = get(),
            cleanup = get(),
            unusedDirectories = get(),
            bindings = get(),
            inAppNotificationSettings = get(),
        )
    } bind AccountRepository::class
    single<AppClient> { DefaultAppClient(context = get()) }

    // Adapted from TelegramCore's UnauthorizedAccountStateManager: a sign-in's instance folds its updates too.
    scope(UnauthorizedAccountScope) {
        scopedOf(::AccountStore) { bind<ManagedOperation>() }
    }
    scope(AccountScope) {
        scopedOf(::AccountStore) { bind<ManagedOperation>() }
        scopedOf(::SelfUserOptions)
        scopedOf(::FutureLoginTokens) { bind<ManagedOperation>() }
        scopedOf(::AccountLoggedOut) { bind<ManagedOperation>() }
        scopedOf(::DefaultAccountDataRepository) { bind<AccountDataRepository>() }
    }
}
