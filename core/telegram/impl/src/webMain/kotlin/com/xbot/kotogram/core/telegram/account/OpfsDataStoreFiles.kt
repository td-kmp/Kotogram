package com.xbot.kotogram.core.telegram.account

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.core.okio.OkioSerializer
import androidx.datastore.core.okio.WebOpfsStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesSerializer
import androidx.datastore.preferences.core.emptyPreferences
import com.xbot.kotogram.core.telegram.extensions.passingFailure
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope

// Workaround: localStorage holds a few MB for the whole origin, less than one bot may keep; OPFS has the origin's quota.
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class OpfsDataStoreFiles : DataStoreFiles {
    override fun <T> open(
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

    override fun openPreferences(
        location: String,
        scope: CoroutineScope,
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        storage = WebOpfsStorage(PreferencesSerializer, location),
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        scope = scope,
    )
}
