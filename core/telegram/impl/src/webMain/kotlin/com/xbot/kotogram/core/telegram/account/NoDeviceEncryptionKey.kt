package com.xbot.kotogram.core.telegram.account

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding

@ContributesBinding(AppScope::class)
internal object NoDeviceEncryptionKey : DeviceEncryptionKey {
    override suspend fun getOrCreate(): ByteArray = ByteArray(0)
}
