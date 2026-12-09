package com.xbot.kotogram.core.telegram.di

import androidx.datastore.core.DataStore
import androidx.datastore.core.Storage
import androidx.datastore.core.okio.WebLocalStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesSerializer
import com.xbot.kotogram.core.telegram.account.AccountRecords
import com.xbot.kotogram.core.telegram.account.JsonSerializer
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.TdLib
import io.xbot.tdlib.WorkerTdLib
import org.w3c.dom.Worker
import kotlin.js.ExperimentalWasmJsInterop

@ContributesTo(AppScope::class)
@BindingContainer
object WebTelegramBindings {
    // Workaround: the page runs one TDLib worker, which WorkerTdLib and the worker's files share.
    @Provides
    @SingleIn(AppScope::class)
    fun tdlibWorker(): Worker = createWorker()

    @Provides
    @SingleIn(AppScope::class)
    fun tdLib(worker: Worker): TdLib = WorkerTdLib(worker)

    // Workaround: DataStore's createWithPath is sessionStorage on the web, which a closed tab loses.
    @Provides
    fun accountRecordsStorage(): Storage<AccountRecords> = WebLocalStorage(
        JsonSerializer(AccountRecords.serializer(), AccountRecords()),
        "kotogram/$accountsDirectoryName/records",
    )

    @Provides
    @SingleIn(AppScope::class)
    fun appPreferences(): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        storage = WebLocalStorage(PreferencesSerializer, "kotogram/$accountsDirectoryName/app"),
    )

    // Workaround: TDLib's web build answers addProxy with "unsupported for the platform".
    @Provides
    @ProxiesSupported
    fun proxiesSupported(): Boolean = false

    @Provides
    @SecureStorageLocation
    fun secureStorageLocation(): String = "kotogram-$accountsDirectoryName-secure_storage"
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun createWorker(): Worker =
    js("""new Worker(new URL("tdlib-worker/worker.js", import.meta.url), { type: "module" })""")
