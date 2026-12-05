package com.xbot.kotogram.core.telegram.di

import android.os.Build
import com.xbot.kotogram.core.telegram.account.DeviceEncryptionKey
import com.xbot.kotogram.core.telegram.account.InitializationArguments
import com.xbot.kotogram.core.telegram.account.KeystoreDeviceEncryptionKey
import org.koin.android.ext.koin.androidContext
import org.koin.core.scope.Scope
import java.io.File
import java.util.Locale

internal actual fun Scope.platformDataDirectory(): String =
    File(androidContext().filesDir, accountsDirectoryName).absolutePath

internal actual fun Scope.platformInitializationArguments(): InitializationArguments {
    val context = androidContext()
    return InitializationArguments.of(
        systemLanguageCode = Locale.getDefault().toLanguageTag(),
        deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
        systemVersion = "Android ${Build.VERSION.RELEASE}",
        applicationVersion = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty(),
    )
}

internal actual fun Scope.platformDeviceEncryptionKey(): DeviceEncryptionKey =
    KeystoreDeviceEncryptionKey(androidContext())
