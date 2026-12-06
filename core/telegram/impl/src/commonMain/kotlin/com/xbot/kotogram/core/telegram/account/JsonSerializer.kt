package com.xbot.kotogram.core.telegram.account

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.okio.OkioSerializer
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okio.BufferedSink
import okio.BufferedSource

internal class JsonSerializer<T>(
    private val serializer: KSerializer<T>,
    override val defaultValue: T,
) : OkioSerializer<T> {
    override suspend fun readFrom(source: BufferedSource): T = try {
        json.decodeFromString(serializer, source.readUtf8())
    } catch (e: SerializationException) {
        throw CorruptionException("A storage can't be read", e)
    }

    override suspend fun writeTo(
        t: T,
        sink: BufferedSink,
    ) {
        sink.writeUtf8(json.encodeToString(serializer, t))
    }

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}
