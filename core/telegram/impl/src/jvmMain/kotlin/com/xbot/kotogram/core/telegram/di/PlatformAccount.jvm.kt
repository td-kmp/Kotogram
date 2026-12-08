package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.DeviceEncryptionKey
import com.xbot.kotogram.core.telegram.account.FileDeviceEncryptionKey
import com.xbot.kotogram.core.telegram.account.InitializationArguments
import java.io.File
import java.util.Locale

internal actual fun platformDataDirectory(context: PlatformContext): String =
    File(File(appDataDirectory(), "Kotogram"), accountsDirectoryName).absolutePath

internal actual fun platformInitializationArguments(context: PlatformContext): InitializationArguments =
    InitializationArguments.of(
        systemLanguageCode = Locale.getDefault().toLanguageTag(),
        deviceModel = "Desktop",
        systemVersion = "${System.getProperty("os.name")} ${System.getProperty("os.version")}",
        applicationVersion = System.getProperty("jpackage.app-version") ?: "dev",
    )

internal actual fun platformDeviceEncryptionKey(
    context: PlatformContext,
    dataDirectory: String,
): DeviceEncryptionKey = FileDeviceEncryptionKey("$dataDirectory/device.key")

private fun appDataDirectory(): File {
    val home = System.getProperty("user.home")
    val os = System.getProperty("os.name").lowercase()
    return when {
        "mac" in os -> File(home, "Library/Application Support")
        "win" in os -> File(System.getenv("APPDATA") ?: home)
        else -> File(System.getenv("XDG_DATA_HOME") ?: "$home/.local/share")
    }
}
