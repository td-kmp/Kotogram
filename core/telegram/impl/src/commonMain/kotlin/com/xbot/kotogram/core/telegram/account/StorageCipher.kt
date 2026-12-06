package com.xbot.kotogram.core.telegram.account

internal interface StorageCipher {
    suspend fun isAvailable(): Boolean

    suspend fun encrypt(plaintext: ByteArray): ByteArray

    suspend fun decrypt(ciphertext: ByteArray): ByteArray
}
