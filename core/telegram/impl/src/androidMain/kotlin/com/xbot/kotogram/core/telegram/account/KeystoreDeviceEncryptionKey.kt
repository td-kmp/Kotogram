package com.xbot.kotogram.core.telegram.account

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import co.touchlab.kermit.Logger
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.kotlincrypto.random.CryptoRand
import java.io.File
import java.io.IOException
import java.security.KeyStore
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

// Adapted from Telegram for iOS's device key, wrapped here by the Android Keystore instead of resting in a plain file.
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class KeystoreDeviceEncryptionKey(
    private val context: Context,
) : DeviceEncryptionKey {
    private val mutex = Mutex()

    override suspend fun getOrCreate(): ByteArray = withContext(Dispatchers.IO) {
        mutex.withLock { read() ?: create() }
    }

    // Workaround: only a key that can't come back is replaced; a Keystore that fails for now must not cost the accounts.
    private fun read(): ByteArray? = keystore("The device key can't be read") {
        val stored = keyFile().takeIf(File::exists)?.readBytes()
        val wrappingKey = storedWrappingKey()
        if (stored == null || wrappingKey == null || stored.size <= IV_SIZE) null else unwrap(stored, wrappingKey)
    }

    private fun unwrap(
        stored: ByteArray,
        wrappingKey: SecretKey,
    ): ByteArray? = try {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, wrappingKey, GCMParameterSpec(TAG_BITS, stored, 0, IV_SIZE))
        cipher.doFinal(stored, IV_SIZE, stored.size - IV_SIZE)
    } catch (e: AEADBadTagException) {
        Logger.e(e) { "The device key doesn't open with its wrapping key, a new one replaces it" }
        null
    }

    private fun create(): ByteArray = keystore("The device key can't be written") {
        val key = CryptoRand.Default.nextBytes(ByteArray(KEY_SIZE))
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, storedWrappingKey() ?: newWrappingKey())
        val temporary = File(context.noBackupFilesDir, "device.key.tmp")
        temporary.writeBytes(cipher.iv + cipher.doFinal(key))
        if (!temporary.renameTo(keyFile())) throw IOException("The device key wasn't moved into place")
        key
    }

    private fun storedWrappingKey(): SecretKey? =
        KeyStore.getInstance(KEY_STORE).apply { load(null) }.getKey(ALIAS, null) as? SecretKey

    private fun newWrappingKey(): SecretKey {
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
