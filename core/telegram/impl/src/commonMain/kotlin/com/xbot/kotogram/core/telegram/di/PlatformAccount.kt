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

internal expect fun platformTdLib(): TdLib

internal expect fun platformInitializationArguments(context: PlatformContext): InitializationArguments

internal expect fun platformDataDirectory(context: PlatformContext): String

internal expect fun platformAccountDirectories(dataDirectory: String): AccountDirectories

internal expect fun platformDeviceEncryptionKey(
    context: PlatformContext,
    dataDirectory: String,
): DeviceEncryptionKey

internal expect fun platformAccountRecordsStorage(dataDirectory: String): Storage<AccountRecords>

internal expect fun platformAppPreferences(dataDirectory: String): DataStore<Preferences>

internal val accountsDirectoryName: String
    get() = if (TelegramApiConfig.USE_TEST_DC) "accounts-test" else "accounts"
