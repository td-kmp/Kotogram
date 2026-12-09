package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.platform.linux.LinuxSecretService
import com.xbot.kotogram.core.platform.macos.MacKeychain
import com.xbot.kotogram.core.platform.windows.WindowsCredentials
import com.xbot.kotogram.core.telegram.account.DesktopStorageCipher
import com.xbot.kotogram.core.telegram.account.DeviceEncryptionKey
import com.xbot.kotogram.core.telegram.account.FileDeviceEncryptionKey
import com.xbot.kotogram.core.telegram.account.StorageCipher
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import okio.FileSystem

@ContributesTo(AppScope::class)
@BindingContainer
object JvmTelegramBindings {
    @Provides
    fun fileSystem(): FileSystem = FileSystem.SYSTEM

    @Provides
    @SingleIn(AppScope::class)
    fun deviceEncryptionKey(@TelegramDataDirectory dataDirectory: String): DeviceEncryptionKey =
        FileDeviceEncryptionKey("$dataDirectory/device.key")

    @Provides
    @SingleIn(AppScope::class)
    fun storageCipher(): StorageCipher {
        val os = System.getProperty("os.name")
        val arch = System.getProperty("os.arch")
        return when {
            os.startsWith("Mac") && arch == "aarch64" ->
                MacKeychain(SERVICE, KEY).let { DesktopStorageCipher({ true }, it::read, it::write) }

            os.startsWith("Windows") && arch == "amd64" ->
                WindowsCredentials("$SERVICE/$KEY").let { DesktopStorageCipher({ true }, it::read, it::write) }

            os.startsWith("Linux") && arch == "amd64" ->
                LinuxSecretService(KEY, "$SERVICE $KEY").let {
                    DesktopStorageCipher(it::isAvailable, it::read, it::write)
                }

            else -> DesktopStorageCipher(isStoreAvailable = { false }, read = { null }, write = { false })
        }
    }

    private const val SERVICE = "Kotogram"
    private const val KEY = "Mini App storage key"
}
