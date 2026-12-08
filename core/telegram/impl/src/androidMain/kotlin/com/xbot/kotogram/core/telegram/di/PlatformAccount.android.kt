package com.xbot.kotogram.core.telegram.di

import android.os.Build
import com.xbot.kotogram.core.telegram.account.DeviceEncryptionKey
import com.xbot.kotogram.core.telegram.account.InitializationArguments
import com.xbot.kotogram.core.telegram.account.KeystoreDeviceEncryptionKey
import java.io.File
import java.util.Locale

internal actual fun platformDataDirectory(context: PlatformContext): String =
    File(context.filesDir, accountsDirectoryName).absolutePath

internal actual fun platformInitializationArguments(context: PlatformContext): InitializationArguments {
    val context = context
    return InitializationArguments.of(
        systemLanguageCode = Locale.getDefault().toLanguageTag(),
        deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
        systemVersion = "Android ${Build.VERSION.RELEASE}",
        applicationVersion = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty(),
    )
}

internal actual fun platformDeviceEncryptionKey(
    context: PlatformContext,
    dataDirectory: String,
): DeviceEncryptionKey = KeystoreDeviceEncryptionKey(context)
