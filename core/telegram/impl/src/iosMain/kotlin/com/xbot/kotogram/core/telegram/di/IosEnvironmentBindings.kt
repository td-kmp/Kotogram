package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.InitializationArguments
import com.xbot.kotogram.core.telegram.network.PathNetworkMonitor
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.NetworkType
import kotlinx.coroutines.flow.Flow
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSBundle
import platform.Foundation.NSLocale
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.Foundation.preferredLanguages
import platform.UIKit.UIDevice

@ContributesTo(AppScope::class)
@BindingContainer
object IosEnvironmentBindings {
    @Provides
    @SingleIn(AppScope::class)
    @TelegramDataDirectory
    fun dataDirectory(): String {
        val support = NSSearchPathForDirectoriesInDomains(
            NSApplicationSupportDirectory,
            NSUserDomainMask,
            true,
        ).first() as String
        return "$support/$accountsDirectoryName"
    }

    @Provides
    @SingleIn(AppScope::class)
    fun initializationArguments(): InitializationArguments {
        val device = UIDevice.currentDevice
        return InitializationArguments.of(
            systemLanguageCode = NSLocale.preferredLanguages.firstOrNull() as? String ?: "en",
            deviceModel = device.model,
            systemVersion = "${device.systemName} ${device.systemVersion}",
            applicationVersion =
                NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: "",
        )
    }

    @Provides
    fun networkTypes(): Flow<NetworkType> = PathNetworkMonitor().networkTypes()
}
