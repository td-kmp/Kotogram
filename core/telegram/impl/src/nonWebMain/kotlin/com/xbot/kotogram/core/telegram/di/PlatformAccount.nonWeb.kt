package com.xbot.kotogram.core.telegram.di

import androidx.datastore.core.DataStore
import androidx.datastore.core.Storage
import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.xbot.kotogram.core.telegram.account.AccountDirectories
import com.xbot.kotogram.core.telegram.account.AccountRecords
import com.xbot.kotogram.core.telegram.account.FileAccountDirectories
import com.xbot.kotogram.core.telegram.account.JsonSerializer
import io.xbot.tdlib.NativeTdLib
import io.xbot.tdlib.TdLib
import okio.Path.Companion.toPath
import org.koin.core.scope.Scope

internal actual fun platformTdLib(): TdLib = NativeTdLib

internal actual fun Scope.platformAccountDirectories(): AccountDirectories =
    FileAccountDirectories(get(TelegramDataDirectory))

internal actual fun Scope.platformAccountRecordsStorage(): Storage<AccountRecords> {
    val root = get<String>(TelegramDataDirectory)
    val serializer = JsonSerializer(AccountRecords.serializer(), AccountRecords())
    return OkioStorage(systemFileSystem, serializer) { "$root/records.json".toPath() }
}

internal actual fun Scope.platformAppPreferences(): DataStore<Preferences> {
    val root = get<String>(TelegramDataDirectory)
    return PreferenceDataStoreFactory.createWithPath { "$root/app.preferences_pb".toPath() }
}
