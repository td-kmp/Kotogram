package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.InitializationArguments
import com.xbot.kotogram.core.telegram.network.BrowserNetworkMonitor
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.NetworkType
import kotlinx.browser.window
import kotlinx.coroutines.flow.Flow

@ContributesTo(AppScope::class)
@BindingContainer
object WebEnvironmentBindings {
    @Provides
    @SingleIn(AppScope::class)
    @TelegramDataDirectory
    fun dataDirectory(): String = "/tdlib/$accountsDirectoryName"

    @Provides
    @SingleIn(AppScope::class)
    fun initializationArguments(): InitializationArguments = InitializationArguments.of(
        systemLanguageCode = window.navigator.language,
        deviceModel = "Web",
        systemVersion = window.navigator.userAgent,
        applicationVersion = "web",
    )

    @Provides
    fun networkTypes(): Flow<NetworkType> = BrowserNetworkMonitor().networkTypes()
}
