package com.xbot.kotogram.core.telegram.di

import androidx.datastore.core.DataStore
import androidx.datastore.core.okio.OkioSerializer
import androidx.datastore.preferences.core.Preferences
import com.xbot.kotogram.core.telegram.account.StorageCipher
import kotlinx.coroutines.CoroutineScope
import org.koin.core.scope.Scope

internal expect fun <T> platformDataStore(
    location: String,
    serializer: OkioSerializer<T>,
    scope: CoroutineScope,
): DataStore<T>

internal expect fun platformPreferencesDataStore(
    location: String,
    scope: CoroutineScope,
): DataStore<Preferences>

internal expect fun Scope.platformSecureStorageLocation(): String

internal expect fun Scope.platformStorageCipher(): StorageCipher
