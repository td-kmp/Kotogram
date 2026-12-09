package com.xbot.kotogram.core.telegram.account

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.security.KeyStore
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

// Adapted from Telegram Android's BotStorage: AES-GCM by a key that never leaves the AndroidKeyStore.
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class KeystoreStorageCipher : StorageCipher {
    private val mutex = Mutex()

    override suspend fun isAvailable(): Boolean = true

    override suspend fun encrypt(plaintext: ByteArray): ByteArray = withContext(Dispatchers.IO) {
        val key = key()
        keystore("A storage can't be encrypted") {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            cipher.iv + cipher.doFinal(plaintext)
        }
    }

    override suspend fun decrypt(ciphertext: ByteArray): ByteArray = withContext(Dispatchers.IO) {
        if (ciphertext.size <= IV_SIZE) throw StorageCipherException("A storage is too short", isDataLost = true)
        val key = key()
        keystore("A storage can't be decrypted") {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, ciphertext, 0, IV_SIZE))
            try {
                cipher.doFinal(ciphertext, IV_SIZE, ciphertext.size - IV_SIZE)
            } catch (e: AEADBadTagException) {
                throw StorageCipherException("A storage doesn't open with its key", e, isDataLost = true)
            }
        }
    }

    private suspend fun key(): SecretKey = mutex.withLock {
        keystore("The storage key can't be had") { stored() ?: generated() }
    }

    private fun stored(): SecretKey? =
        KeyStore.getInstance(KEY_STORE).apply { load(null) }.getKey(ALIAS, null) as? SecretKey

    private fun generated(): SecretKey {
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEY_STORE)
        generator.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_BITS)
                .build(),
        )
        return generator.generateKey()
    }

    private companion object {
        const val KEY_STORE = "AndroidKeyStore"
        const val ALIAS = "kotogram.bot_storage"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val KEY_BITS = 256
        const val IV_SIZE = 12
        const val TAG_BITS = 128
    }
}
