package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.AccountDirectories
import com.xbot.kotogram.core.telegram.account.DeviceEncryptionKey
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

@ContributesTo(AppScope::class)
@BindingContainer
object AccountBindings {
    @Provides
    @SingleIn(AppScope::class)
    @ForScope(AppScope::class)
    fun appScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Provides
    @SingleIn(AppScope::class)
    fun accountDirectories(@TelegramDataDirectory dataDirectory: String): AccountDirectories =
        platformAccountDirectories(dataDirectory)

    @Provides
    @SingleIn(AppScope::class)
    fun deviceEncryptionKey(
        context: PlatformContext,
        @TelegramDataDirectory dataDirectory: String,
    ): DeviceEncryptionKey = platformDeviceEncryptionKey(context, dataDirectory)
}
