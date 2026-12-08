package com.xbot.kotogram.core.telegram.di

import androidx.datastore.core.DataStore
import androidx.datastore.core.Storage
import androidx.datastore.core.okio.WebLocalStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesSerializer
import com.xbot.kotogram.core.telegram.account.AccountDirectories
import com.xbot.kotogram.core.telegram.account.AccountRecords
import com.xbot.kotogram.core.telegram.account.DeviceEncryptionKey
import com.xbot.kotogram.core.telegram.account.InitializationArguments
import com.xbot.kotogram.core.telegram.account.JsonSerializer
import com.xbot.kotogram.core.telegram.account.NoDeviceEncryptionKey
import com.xbot.kotogram.core.telegram.account.WorkerAccountDirectories
import io.xbot.tdlib.TdLib
import io.xbot.tdlib.WorkerTdLib
import kotlinx.browser.window
import org.w3c.dom.Worker
import kotlin.js.ExperimentalWasmJsInterop

// Workaround: the page runs one TDLib worker, which WorkerTdLib and the worker's files share.
internal val tdlibWorker: Worker by lazy { createWorker() }

internal actual fun platformTdLib(): TdLib = WorkerTdLib(tdlibWorker)

@OptIn(ExperimentalWasmJsInterop::class)
private fun createWorker(): Worker =
    js("""new Worker(new URL("tdlib-worker/worker.js", import.meta.url), { type: "module" })""")

internal actual fun platformInitializationArguments(context: PlatformContext): InitializationArguments =
    InitializationArguments.of(
        systemLanguageCode = window.navigator.language,
        deviceModel = "Web",
        systemVersion = window.navigator.userAgent,
        applicationVersion = "web",
    )

internal actual fun platformDataDirectory(context: PlatformContext): String = "/tdlib/$accountsDirectoryName"

internal actual fun platformAccountDirectories(dataDirectory: String): AccountDirectories =
    WorkerAccountDirectories(dataDirectory)

internal actual fun platformDeviceEncryptionKey(
    context: PlatformContext,
    dataDirectory: String,
): DeviceEncryptionKey = NoDeviceEncryptionKey

// Workaround: DataStore's createWithPath is sessionStorage on the web, which a closed tab loses.
internal actual fun platformAccountRecordsStorage(dataDirectory: String): Storage<AccountRecords> = WebLocalStorage(
    JsonSerializer(AccountRecords.serializer(), AccountRecords()),
    "kotogram/$accountsDirectoryName/records",
)

internal actual fun platformAppPreferences(dataDirectory: String): DataStore<Preferences> =
    PreferenceDataStoreFactory.create(
        storage = WebLocalStorage(PreferencesSerializer, "kotogram/$accountsDirectoryName/app"),
    )
