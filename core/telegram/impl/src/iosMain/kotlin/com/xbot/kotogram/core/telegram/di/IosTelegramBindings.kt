package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.DeviceEncryptionKey
import com.xbot.kotogram.core.telegram.account.FileDeviceEncryptionKey
import com.xbot.kotogram.core.telegram.localization.IosPlatformLanguage
import com.xbot.kotogram.core.telegram.localization.PlatformLanguage
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import okio.FileSystem

@ContributesTo(AppScope::class)
@BindingContainer
object IosTelegramBindings {
    @Provides
    fun fileSystem(): FileSystem = FileSystem.SYSTEM

    @Provides
    @SingleIn(AppScope::class)
    fun deviceEncryptionKey(@TelegramDataDirectory dataDirectory: String): DeviceEncryptionKey =
        FileDeviceEncryptionKey("$dataDirectory/device.key")

    @Provides
    fun platformLanguage(): PlatformLanguage? = IosPlatformLanguage()
}
