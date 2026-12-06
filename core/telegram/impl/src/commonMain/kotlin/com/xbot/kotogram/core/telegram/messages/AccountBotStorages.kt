package com.xbot.kotogram.core.telegram.messages

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.xbot.kotogram.core.telegram.account.AccountDirectories
import com.xbot.kotogram.core.telegram.account.JsonSerializer
import com.xbot.kotogram.core.telegram.account.TdlibInstance
import com.xbot.kotogram.core.telegram.di.platformDataStore
import com.xbot.kotogram.core.telegram.di.platformPreferencesDataStore
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// Adapted from TelegramCore's botStorageState and botBiometricsState: a bot's storage apiece, and the biometry of all.
internal class AccountBotStorages(
    private val instance: TdlibInstance,
    private val directories: AccountDirectories,
) {
    private val opening = Mutex()
    private var devices = persistentMapOf<Long, DataStore<Preferences>>()

    val biometrics: DataStore<BotBiometricsStates> by lazy {
        platformDataStore(
            location = directories.storage(instance.id, BIOMETRICS),
            serializer = JsonSerializer(BotBiometricsStates.serializer(), BotBiometricsStates()),
            scope = instance.scope,
        )
    }

    suspend fun device(botUserId: Long): DataStore<Preferences> = opening.withLock {
        devices[botUserId] ?: platformPreferencesDataStore(
            location = directories.storage(instance.id, "bot-$botUserId.preferences_pb"),
            scope = instance.scope,
        ).also { devices = devices.putting(botUserId, it) }
    }

    private companion object {
        const val BIOMETRICS = "bot-biometrics.json"
    }
}
