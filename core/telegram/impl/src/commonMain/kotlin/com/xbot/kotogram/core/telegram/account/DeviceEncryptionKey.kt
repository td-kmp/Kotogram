package com.xbot.kotogram.core.telegram.account

internal interface DeviceEncryptionKey {
    suspend fun getOrCreate(): ByteArray
}
