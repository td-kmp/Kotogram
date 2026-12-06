package com.xbot.kotogram.core.telegram.account

internal class FakeStorageCipher(
    private val isSupported: Boolean = true,
) : StorageCipher {
    override suspend fun isAvailable(): Boolean = isSupported

    override suspend fun encrypt(plaintext: ByteArray): ByteArray = plaintext.reversedArray()

    override suspend fun decrypt(ciphertext: ByteArray): ByteArray = ciphertext.reversedArray()
}
