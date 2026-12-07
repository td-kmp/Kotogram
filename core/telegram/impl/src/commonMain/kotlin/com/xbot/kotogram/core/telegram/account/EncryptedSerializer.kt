package com.xbot.kotogram.core.telegram.account

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.okio.OkioSerializer
import okio.Buffer
import okio.BufferedSink
import okio.BufferedSource
import okio.IOException

// Adapted from DataStore's AeadSerializer: only data its key doesn't open is corrupt; a key not to be had now fails.
internal class EncryptedSerializer<T>(
    private val serializer: OkioSerializer<T>,
    private val cipher: StorageCipher,
) : OkioSerializer<T> {
    override val defaultValue: T
        get() = serializer.defaultValue

    override suspend fun readFrom(source: BufferedSource): T {
        val ciphertext = source.readByteArray()
        val plaintext = if (ciphertext.isEmpty()) ciphertext else decrypt(ciphertext)
        return serializer.readFrom(Buffer().write(plaintext))
    }

    override suspend fun writeTo(
        t: T,
        sink: BufferedSink,
    ) {
        val plaintext = Buffer()
        serializer.writeTo(t, plaintext)
        val ciphertext = try {
            cipher.encrypt(plaintext.readByteArray())
        } catch (e: StorageCipherException) {
            throw IOException(e.message, e)
        }
        sink.write(ciphertext)
    }

    private suspend fun decrypt(ciphertext: ByteArray): ByteArray = try {
        cipher.decrypt(ciphertext)
    } catch (e: StorageCipherException) {
        throw if (e.isDataLost) CorruptionException("A storage can't be decrypted", e) else IOException(e.message, e)
    }
}
