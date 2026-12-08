package com.xbot.kotogram.core.telegram.account

interface DeviceEncryptionKey {
    suspend fun getOrCreate(): ByteArray
}
