package com.xbot.kotogram.core.telegram.account

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.okio.OkioSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okio.BufferedSink
import okio.BufferedSource

internal object AccountRecordsSerializer : OkioSerializer<AccountRecords> {
    override val defaultValue: AccountRecords = AccountRecords()

    override suspend fun readFrom(source: BufferedSource): AccountRecords = try {
        json.decodeFromString(AccountRecords.serializer(), source.readUtf8())
    } catch (e: SerializationException) {
        throw CorruptionException("The account records can't be read", e)
    }

    override suspend fun writeTo(
        t: AccountRecords,
        sink: BufferedSink,
    ) {
        sink.writeUtf8(json.encodeToString(AccountRecords.serializer(), t))
    }

    private val json = Json { ignoreUnknownKeys = true }
}
