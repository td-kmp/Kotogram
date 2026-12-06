package com.xbot.kotogram.core.telegram.messages

import androidx.datastore.core.DataStore
import com.xbot.kotogram.core.telegram.account.EncryptedSerializer
import com.xbot.kotogram.core.telegram.account.JsonSerializer
import com.xbot.kotogram.core.telegram.account.StorageCipher
import com.xbot.kotogram.core.telegram.di.platformDataStore
import kotlinx.coroutines.CoroutineScope

// Adapted from Telegram Android's BotStorage: every account's secure storage in one encrypted file of the app.
internal class AppSecureStorage(
    private val cipher: StorageCipher,
    location: String,
    scope: CoroutineScope,
) {
    val data: DataStore<SecureStorages> = platformDataStore(
        location = location,
        serializer = EncryptedSerializer(JsonSerializer(SecureStorages.serializer(), SecureStorages()), cipher),
        scope = scope,
    )

    suspend fun isAvailable(): Boolean = cipher.isAvailable()
}
