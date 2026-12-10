package com.xbot.kotogram.core.telegram.account

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.core.okio.OkioSerializer
import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import okio.FileSystem
import okio.Path.Companion.toPath

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class OkioDataStoreFiles(
    private val fileSystem: FileSystem,
) : DataStoreFiles {
    override fun <T> open(
        location: String,
        serializer: OkioSerializer<T>,
        scope: CoroutineScope,
    ): DataStore<T> = DataStoreFactory.create(
        storage = OkioStorage(fileSystem, serializer) { location.toPath() },
        corruptionHandler = ReplaceFileCorruptionHandler { serializer.defaultValue },
        scope = scope,
    )

    override fun openPreferences(
        location: String,
        scope: CoroutineScope,
    ): DataStore<Preferences> = PreferenceDataStoreFactory.createWithPath(
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        scope = scope,
    ) { location.toPath() }
}
