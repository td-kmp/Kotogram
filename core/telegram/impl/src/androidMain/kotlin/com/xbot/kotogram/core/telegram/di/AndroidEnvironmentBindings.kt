package com.xbot.kotogram.core.telegram.di

import android.content.Context
import android.net.ConnectivityManager
import android.os.Build
import com.xbot.kotogram.core.telegram.account.InitializationArguments
import com.xbot.kotogram.core.telegram.network.ConnectivityNetworkMonitor
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.NetworkType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import java.io.File
import java.util.Locale

@ContributesTo(AppScope::class)
@BindingContainer
object AndroidEnvironmentBindings {
    @Provides
    @SingleIn(AppScope::class)
    @TelegramDataDirectory
    fun dataDirectory(context: Context): String = File(context.filesDir, accountsDirectoryName).absolutePath

    @Provides
    @SingleIn(AppScope::class)
    fun initializationArguments(context: Context): InitializationArguments = InitializationArguments.of(
        systemLanguageCode = Locale.getDefault().toLanguageTag(),
        deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
        systemVersion = "Android ${Build.VERSION.RELEASE}",
        applicationVersion = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty(),
    )

    @Provides
    fun networkTypes(context: Context): Flow<NetworkType> =
        context.getSystemService(ConnectivityManager::class.java)?.let { ConnectivityNetworkMonitor(it).networkTypes() }
            ?: emptyFlow()
}
