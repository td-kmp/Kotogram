package com.xbot.kotogram.core.telegram.account

import co.touchlab.kermit.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.kotlincrypto.random.CryptoRand
import java.security.GeneralSecurityException
import java.util.Base64
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

internal class DesktopStorageCipher(
    private val isStoreAvailable: () -> Boolean,
    private val read: () -> String?,
    private val write: (String) -> Boolean,
) : StorageCipher {
    private val mutex = Mutex()
    private var key: SecretKey? = null

    override suspend fun isAvailable(): Boolean = withContext(Dispatchers.IO) { isStoreAvailable() }

    override suspend fun encrypt(plaintext: ByteArray): ByteArray {
        val key = key()
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            cipher.iv + cipher.doFinal(plaintext)
        } catch (e: GeneralSecurityException) {
            throw StorageCipherException("A storage can't be encrypted", e)
        }
    }

    override suspend fun decrypt(ciphertext: ByteArray): ByteArray {
        if (ciphertext.size <= IV_SIZE) throw StorageCipherException("A storage is too short", isDataLost = true)
        val key = key()
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, ciphertext, 0, IV_SIZE))
            cipher.doFinal(ciphertext, IV_SIZE, ciphertext.size - IV_SIZE)
        } catch (e: GeneralSecurityException) {
            throw StorageCipherException("A storage can't be decrypted", e, isDataLost = e is AEADBadTagException)
        }
    }

    private suspend fun key(): SecretKey = mutex.withLock {
        key ?: withContext(Dispatchers.IO) { stored() ?: created() }.also { key = it }
    }

    // Adapted from Telegram for iOS's deviceSpecificEncryptionParameters: a key of the wrong size is made anew.
    private fun stored(): SecretKey? = secretStore("read") { read() }
        ?.let(::decoded)
        ?.takeIf { it.size == KEY_SIZE }
        ?.let { SecretKeySpec(it, ALGORITHM) }

    private fun decoded(stored: String): ByteArray? = try {
        Base64.getDecoder().decode(stored)
    } catch (e: IllegalArgumentException) {
        Logger.w(e) { "The stored key isn't Base64, a new one replaces it" }
        null
    }

    private fun created(): SecretKey {
        val bytes = CryptoRand.Default.nextBytes(ByteArray(KEY_SIZE))
        if (!secretStore("written") { write(Base64.getEncoder().encodeToString(bytes)) }) {
            throw StorageCipherException("The system's secret store didn't keep the key")
        }
        return SecretKeySpec(bytes, ALGORITHM)
    }

    // Workaround: each native module's proxy throws its own KotlinNativeException, a RuntimeException.
    @Suppress("TooGenericExceptionCaught")
    private inline fun <T> secretStore(
        action: String,
        block: () -> T,
    ): T = try {
        block()
    } catch (e: RuntimeException) {
        throw StorageCipherException("The system's secret store can't be $action", e)
    }

    private companion object {
        const val ALGORITHM = "AES"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val KEY_SIZE = 32
        const val IV_SIZE = 12
        const val TAG_BITS = 128
    }
}
