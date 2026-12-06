package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.platform.linux.LinuxSecretService
import com.xbot.kotogram.core.platform.macos.MacKeychain
import com.xbot.kotogram.core.platform.windows.WindowsCredentials
import com.xbot.kotogram.core.telegram.account.DesktopStorageCipher
import com.xbot.kotogram.core.telegram.account.StorageCipher
import org.koin.core.scope.Scope

internal actual fun Scope.platformStorageCipher(): StorageCipher {
    val os = System.getProperty("os.name")
    val arch = System.getProperty("os.arch")
    return when {
        os.startsWith("Mac") && arch == "aarch64" ->
            MacKeychain(SERVICE, KEY).let { DesktopStorageCipher({ true }, it::read, it::write) }

        os.startsWith("Windows") && arch == "amd64" ->
            WindowsCredentials("$SERVICE/$KEY").let { DesktopStorageCipher({ true }, it::read, it::write) }

        os.startsWith("Linux") && arch == "amd64" ->
            LinuxSecretService(KEY, "$SERVICE $KEY").let { DesktopStorageCipher(it::isAvailable, it::read, it::write) }

        else -> DesktopStorageCipher(isStoreAvailable = { false }, read = { null }, write = { false })
    }
}

private const val SERVICE = "Kotogram"
private const val KEY = "Mini App storage key"
