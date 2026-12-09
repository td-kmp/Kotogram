package com.xbot.kotogram.core.telegram.di

import androidx.datastore.core.DataStore
import androidx.datastore.core.Storage
import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.xbot.kotogram.core.telegram.account.AccountRecords
import com.xbot.kotogram.core.telegram.account.JsonSerializer
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.NativeTdLib
import io.xbot.tdlib.TdLib
import okio.FileSystem
import okio.Path.Companion.toPath

@ContributesTo(AppScope::class)
@BindingContainer
object NonWebTelegramBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun tdLib(): TdLib = NativeTdLib

    @Provides
    fun accountRecordsStorage(
        fileSystem: FileSystem,
        @TelegramDataDirectory dataDirectory: String,
    ): Storage<AccountRecords> =
        OkioStorage(fileSystem, JsonSerializer(AccountRecords.serializer(), AccountRecords())) {
            "$dataDirectory/records.json".toPath()
        }

    @Provides
    @SingleIn(AppScope::class)
    fun appPreferences(@TelegramDataDirectory dataDirectory: String): DataStore<Preferences> =
        PreferenceDataStoreFactory.createWithPath { "$dataDirectory/app.preferences_pb".toPath() }

    @Provides
    @ProxiesSupported
    fun proxiesSupported(): Boolean = true

    @Provides
    @SecureStorageLocation
    fun secureStorageLocation(@TelegramDataDirectory dataDirectory: String): String = "$dataDirectory/secure_storage"
}
