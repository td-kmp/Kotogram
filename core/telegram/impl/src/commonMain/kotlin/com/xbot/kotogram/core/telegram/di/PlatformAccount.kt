package com.xbot.kotogram.core.telegram.di

import androidx.datastore.core.DataStore
import androidx.datastore.core.Storage
import androidx.datastore.preferences.core.Preferences
import com.xbot.kotogram.core.telegram.account.AccountDirectories
import com.xbot.kotogram.core.telegram.account.AccountRecords
import com.xbot.kotogram.core.telegram.account.DeviceEncryptionKey
import com.xbot.kotogram.core.telegram.account.InitializationArguments
import com.xbot.kotogram.core.telegram.account.TelegramApiConfig
import io.xbot.tdlib.TdLib
import org.koin.core.scope.Scope

internal expect fun platformTdLib(): TdLib

internal expect fun Scope.platformInitializationArguments(): InitializationArguments

internal expect fun Scope.platformDataDirectory(): String

internal expect fun Scope.platformAccountDirectories(): AccountDirectories

internal expect fun Scope.platformDeviceEncryptionKey(): DeviceEncryptionKey

internal expect fun Scope.platformAccountRecordsStorage(): Storage<AccountRecords>

internal expect fun Scope.platformAppPreferences(): DataStore<Preferences>

internal val accountsDirectoryName: String
    get() = if (TelegramApiConfig.USE_TEST_DC) "accounts-test" else "accounts"
