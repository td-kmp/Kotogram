package com.xbot.kotogram.core.telegram.di

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import com.xbot.kotogram.core.telegram.account.AccountManager
import com.xbot.kotogram.core.telegram.account.AccountRecords
import com.xbot.kotogram.core.telegram.account.StorageCipher
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

@ContributesTo(AppScope::class)
@BindingContainer
object StorageBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun accountManager(@TelegramDataDirectory dataDirectory: String): AccountManager = AccountManager(
        DataStoreFactory.create(
            storage = platformAccountRecordsStorage(dataDirectory),
            corruptionHandler = ReplaceFileCorruptionHandler { AccountRecords() },
        ),
    )

    @Provides
    @SingleIn(AppScope::class)
    fun appPreferences(@TelegramDataDirectory dataDirectory: String): DataStore<Preferences> =
        platformAppPreferences(dataDirectory)

    @Provides
    @SingleIn(AppScope::class)
    fun storageCipher(): StorageCipher = platformStorageCipher()
}
