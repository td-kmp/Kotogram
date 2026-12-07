package com.xbot.kotogram.core.telegram.di

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.core.okio.OkioSerializer
import androidx.datastore.core.okio.WebOpfsStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesSerializer
import androidx.datastore.preferences.core.emptyPreferences
import com.xbot.kotogram.core.telegram.account.StorageCipher
import com.xbot.kotogram.core.telegram.account.WebCryptoStorageCipher
import com.xbot.kotogram.core.telegram.extensions.passingFailure
import kotlinx.coroutines.CoroutineScope
import org.koin.core.scope.Scope

// Workaround: localStorage holds a few MB for the whole origin, less than one bot may keep; OPFS has the origin's quota.
internal actual fun <T> platformDataStore(
    location: String,
    serializer: OkioSerializer<T>,
    scope: CoroutineScope,
): DataStore<T> = DataStoreFactory.create(
    storage = WebOpfsStorage(serializer, location),
    corruptionHandler = ReplaceFileCorruptionHandler { corruption ->
        corruption.passingFailure()?.let { throw it }
        serializer.defaultValue
    },
    scope = scope,
)

internal actual fun platformPreferencesDataStore(
    location: String,
    scope: CoroutineScope,
): DataStore<Preferences> = PreferenceDataStoreFactory.create(
    storage = WebOpfsStorage(PreferencesSerializer, location),
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
    scope = scope,
)

internal actual fun Scope.platformSecureStorageLocation(): String = "kotogram-$accountsDirectoryName-secure_storage"

internal actual fun Scope.platformStorageCipher(): StorageCipher = WebCryptoStorageCipher()
