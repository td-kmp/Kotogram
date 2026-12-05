package com.xbot.kotogram.core.telegram.account

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import co.touchlab.kermit.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

// Adapted from Telegram for iOS's device key, wrapped here by the Android Keystore instead of resting in a plain file.
internal class KeystoreDeviceEncryptionKey(
    private val context: Context,
) : DeviceEncryptionKey {
    private val mutex = Mutex()

    override suspend fun getOrCreate(): ByteArray = withContext(Dispatchers.IO) {
        mutex.withLock { read() ?: create() }
    }

    private fun read(): ByteArray? {
        val file = keyFile()
        if (!file.exists()) return null
        return try {
            val stored = file.readBytes()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, wrappingKey(), GCMParameterSpec(TAG_BITS, stored, 0, IV_SIZE))
            cipher.doFinal(stored, IV_SIZE, stored.size - IV_SIZE)
        } catch (e: GeneralSecurityException) {
            Logger.e(e) { "The device key can't be unwrapped, a new one replaces it" }
            null
        } catch (e: IOException) {
            Logger.e(e) { "The device key can't be read, a new one replaces it" }
            null
        }
    }

    private fun create(): ByteArray {
        val key = secureRandomBytes(KEY_SIZE)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, wrappingKey())
        keyFile().writeBytes(cipher.iv + cipher.doFinal(key))
        return key
    }

    private fun wrappingKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEY_STORE).apply { load(null) }
        (keyStore.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEY_STORE)
        generator.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_SIZE * Byte.SIZE_BITS)
                .build(),
        )
        return generator.generateKey()
    }

    private fun keyFile() = File(context.noBackupFilesDir, "device.key")

    private companion object {
        const val KEY_STORE = "AndroidKeyStore"
        const val ALIAS = "kotogram.device_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val KEY_SIZE = 32
        const val IV_SIZE = 12
        const val TAG_BITS = 128
    }
}
