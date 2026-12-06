package com.xbot.kotogram.core.telegram.account

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.security.GeneralSecurityException
import java.util.Base64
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
        val key = key()
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, ciphertext, 0, IV_SIZE))
            cipher.doFinal(ciphertext, IV_SIZE, ciphertext.size - IV_SIZE)
        } catch (e: GeneralSecurityException) {
            throw StorageCipherException("A storage can't be decrypted", e)
        }
    }

    private suspend fun key(): SecretKey = mutex.withLock {
        key ?: withContext(Dispatchers.IO) { stored() ?: created() }.also { key = it }
    }

    private fun stored(): SecretKey? = read()?.let { SecretKeySpec(Base64.getDecoder().decode(it), ALGORITHM) }

    private fun created(): SecretKey {
        val bytes = secureRandomBytes(KEY_SIZE)
        if (!write(Base64.getEncoder().encodeToString(bytes))) {
            throw StorageCipherException("The system's secret store didn't keep the key")
        }
        return SecretKeySpec(bytes, ALGORITHM)
    }

    private companion object {
        const val ALGORITHM = "AES"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val KEY_SIZE = 32
        const val IV_SIZE = 12
        const val TAG_BITS = 128
    }
}
