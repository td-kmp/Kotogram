package com.xbot.kotogram.core.telegram.di

import androidx.datastore.core.DataStore
import androidx.datastore.core.okio.OkioSerializer
import androidx.datastore.preferences.core.Preferences
import com.xbot.kotogram.core.telegram.account.StorageCipher
import kotlinx.coroutines.CoroutineScope

internal expect fun <T> platformDataStore(
    location: String,
    serializer: OkioSerializer<T>,
    scope: CoroutineScope,
): DataStore<T>

internal expect fun platformPreferencesDataStore(
    location: String,
    scope: CoroutineScope,
): DataStore<Preferences>

internal expect fun platformSecureStorageLocation(dataDirectory: String): String

internal expect fun platformStorageCipher(): StorageCipher
