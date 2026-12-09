package com.xbot.kotogram.core.telegram.di

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Storage
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import com.xbot.kotogram.core.telegram.account.AccountRecords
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
    fun accountRecords(storage: Storage<AccountRecords>): DataStore<AccountRecords> = DataStoreFactory.create(
        storage = storage,
        corruptionHandler = ReplaceFileCorruptionHandler { AccountRecords() },
    )
}
