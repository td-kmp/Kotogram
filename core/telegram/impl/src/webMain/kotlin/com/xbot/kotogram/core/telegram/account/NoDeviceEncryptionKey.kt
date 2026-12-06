package com.xbot.kotogram.core.telegram.account

internal object NoDeviceEncryptionKey : DeviceEncryptionKey {
    override suspend fun getOrCreate(): ByteArray = ByteArray(0)
}
