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

internal actual fun platformTdLib(): TdLib = NativeTdLib

internal actual fun platformAccountDirectories(dataDirectory: String): AccountDirectories =
    FileAccountDirectories(dataDirectory)

internal actual fun platformAccountRecordsStorage(dataDirectory: String): Storage<AccountRecords> {
    val root = dataDirectory
    val serializer = JsonSerializer(AccountRecords.serializer(), AccountRecords())
    return OkioStorage(systemFileSystem, serializer) { "$root/records.json".toPath() }
}

internal actual fun platformAppPreferences(dataDirectory: String): DataStore<Preferences> {
    val root = dataDirectory
    return PreferenceDataStoreFactory.createWithPath { "$root/app.preferences_pb".toPath() }
}
