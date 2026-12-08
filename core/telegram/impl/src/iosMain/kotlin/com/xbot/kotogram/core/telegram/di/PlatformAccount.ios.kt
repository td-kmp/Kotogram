package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.DeviceEncryptionKey
import com.xbot.kotogram.core.telegram.account.FileDeviceEncryptionKey
import com.xbot.kotogram.core.telegram.account.InitializationArguments
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSBundle
import platform.Foundation.NSLocale
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.Foundation.preferredLanguages
import platform.UIKit.UIDevice

internal actual fun platformDataDirectory(context: PlatformContext): String {
    val support = NSSearchPathForDirectoriesInDomains(
        NSApplicationSupportDirectory,
        NSUserDomainMask,
        true,
    ).first() as String
    return "$support/$accountsDirectoryName"
}

internal actual fun platformInitializationArguments(context: PlatformContext): InitializationArguments {
    val device = UIDevice.currentDevice
    return InitializationArguments.of(
        systemLanguageCode = NSLocale.preferredLanguages.firstOrNull() as? String ?: "en",
        deviceModel = device.model,
        systemVersion = "${device.systemName} ${device.systemVersion}",
        applicationVersion =
            NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: "",
    )
}

internal actual fun platformDeviceEncryptionKey(
    context: PlatformContext,
    dataDirectory: String,
): DeviceEncryptionKey = FileDeviceEncryptionKey("$dataDirectory/device.key")
