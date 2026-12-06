package com.xbot.kotogram.core.telegram.account

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

// Adapted from Telegram Android's BotStorage: AES-GCM by a key that never leaves the AndroidKeyStore.
internal class KeystoreStorageCipher : StorageCipher {
    private val mutex = Mutex()

    override suspend fun isAvailable(): Boolean = true

    override suspend fun encrypt(plaintext: ByteArray): ByteArray = withContext(Dispatchers.IO) {
        try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key())
            cipher.iv + cipher.doFinal(plaintext)
        } catch (e: GeneralSecurityException) {
            throw StorageCipherException("A storage can't be encrypted", e)
        }
    }

    override suspend fun decrypt(ciphertext: ByteArray): ByteArray = withContext(Dispatchers.IO) {
        try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, ciphertext, 0, IV_SIZE))
            cipher.doFinal(ciphertext, IV_SIZE, ciphertext.size - IV_SIZE)
        } catch (e: GeneralSecurityException) {
            throw StorageCipherException("A storage can't be decrypted", e)
        }
    }

    private suspend fun key(): SecretKey = mutex.withLock {
        val keyStore = KeyStore.getInstance(KEY_STORE).apply { load(null) }
        (keyStore.getKey(ALIAS, null) as? SecretKey)?.let { return@withLock it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEY_STORE)
        generator.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_BITS)
                .build(),
        )
        generator.generateKey()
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
