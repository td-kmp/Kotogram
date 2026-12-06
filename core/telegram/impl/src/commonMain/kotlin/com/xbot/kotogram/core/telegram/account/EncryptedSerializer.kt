package com.xbot.kotogram.core.telegram.account

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.okio.OkioSerializer
import okio.Buffer
import okio.BufferedSink
import okio.BufferedSource

// Adapted from DataStore's AeadSerializer in datastore-tink: the wrapped serializer's bytes are encrypted whole.
internal class EncryptedSerializer<T>(
    private val serializer: OkioSerializer<T>,
    private val cipher: StorageCipher,
) : OkioSerializer<T> {
    override val defaultValue: T
        get() = serializer.defaultValue

    override suspend fun readFrom(source: BufferedSource): T {
        val plaintext = try {
            cipher.decrypt(source.readByteArray())
        } catch (e: StorageCipherException) {
            throw CorruptionException("A storage can't be decrypted", e)
        }
        return serializer.readFrom(Buffer().write(plaintext))
    }

    override suspend fun writeTo(
        t: T,
        sink: BufferedSink,
    ) {
        val plaintext = Buffer()
        serializer.writeTo(t, plaintext)
        sink.write(cipher.encrypt(plaintext.readByteArray()))
    }
}
