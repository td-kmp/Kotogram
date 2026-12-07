package com.xbot.kotogram.core.telegram.account

internal class FakeStorageCipher(
    private val isSupported: Boolean = true,
) : StorageCipher {
    @Volatile
    var decryptFailure: StorageCipherException? = null

    override suspend fun isAvailable(): Boolean = isSupported

    override suspend fun encrypt(plaintext: ByteArray): ByteArray = plaintext.reversedArray()

    override suspend fun decrypt(ciphertext: ByteArray): ByteArray {
        decryptFailure?.let { throw it }
        return ciphertext.reversedArray()
    }
}
