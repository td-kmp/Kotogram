package com.xbot.kotogram.core.telegram.account

import androidx.datastore.core.DataStore
import androidx.datastore.core.okio.OkioSerializer
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CoroutineScope

interface DataStoreFiles {
    fun <T> open(
        location: String,
        serializer: OkioSerializer<T>,
        scope: CoroutineScope,
    ): DataStore<T>

    fun openPreferences(
        location: String,
        scope: CoroutineScope,
    ): DataStore<Preferences>
}
