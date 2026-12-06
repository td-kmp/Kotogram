package com.xbot.kotogram.core.telegram.di

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.core.okio.OkioSerializer
import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.CoroutineScope
import okio.Path.Companion.toPath
import org.koin.core.scope.Scope

internal actual fun <T> platformDataStore(
    location: String,
    serializer: OkioSerializer<T>,
    scope: CoroutineScope,
): DataStore<T> = DataStoreFactory.create(
    storage = OkioStorage(systemFileSystem, serializer) { location.toPath() },
    corruptionHandler = ReplaceFileCorruptionHandler { serializer.defaultValue },
    scope = scope,
)

internal actual fun platformPreferencesDataStore(
    location: String,
    scope: CoroutineScope,
): DataStore<Preferences> = PreferenceDataStoreFactory.createWithPath(
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
    scope = scope,
) { location.toPath() }

internal actual fun Scope.platformSecureStorageLocation(): String =
    "${get<String>(TelegramDataDirectory)}/secure_storage"
