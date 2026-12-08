package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.InitializationArguments
import com.xbot.kotogram.core.telegram.network.NetworkTypeManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope

@ContributesTo(AppScope::class)
@BindingContainer
object EnvironmentBindings {
    @Provides
    @SingleIn(AppScope::class)
    @TelegramDataDirectory
    fun dataDirectory(context: PlatformContext): String = platformDataDirectory(context)

    @Provides
    @SingleIn(AppScope::class)
    fun initializationArguments(context: PlatformContext): InitializationArguments =
        platformInitializationArguments(context)

    @Provides
    @SingleIn(AppScope::class)
    fun networkTypeManager(
        @ForScope(AppScope::class) appScope: CoroutineScope,
        context: PlatformContext,
    ): NetworkTypeManager = NetworkTypeManager(appScope, platformNetworkTypes(context))
}
