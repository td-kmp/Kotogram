package com.xbot.kotogram.core.telegram.messages

import androidx.datastore.core.DataStore
import com.xbot.kotogram.core.telegram.account.DataStoreFiles
import com.xbot.kotogram.core.telegram.account.EncryptedSerializer
import com.xbot.kotogram.core.telegram.account.JsonSerializer
import com.xbot.kotogram.core.telegram.account.StorageCipher
import com.xbot.kotogram.core.telegram.di.SecureStorageLocation
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope

// Adapted from Telegram Android's BotStorage: every account's secure storage in one encrypted file of the app.
@Inject
@SingleIn(AppScope::class)
class AppSecureStorage(
    private val cipher: StorageCipher,
    @SecureStorageLocation location: String,
    @ForScope(AppScope::class) scope: CoroutineScope,
    files: DataStoreFiles,
) {
    val data: DataStore<SecureStorages> = files.open(
        location = location,
        serializer = EncryptedSerializer(JsonSerializer(SecureStorages.serializer(), SecureStorages()), cipher),
        scope = scope,
    )

    suspend fun isAvailable(): Boolean = cipher.isAvailable()
}
