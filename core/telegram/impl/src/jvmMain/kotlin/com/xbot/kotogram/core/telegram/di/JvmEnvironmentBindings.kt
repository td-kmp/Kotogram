package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.platform.linux.LinuxNetworkKind
import com.xbot.kotogram.core.platform.linux.LinuxNetworkMonitor
import com.xbot.kotogram.core.platform.macos.MacNetworkKind
import com.xbot.kotogram.core.platform.macos.MacNetworkMonitor
import com.xbot.kotogram.core.platform.windows.WindowsNetworkKind
import com.xbot.kotogram.core.platform.windows.WindowsNetworkMonitor
import com.xbot.kotogram.core.telegram.account.InitializationArguments
import com.xbot.kotogram.core.telegram.extensions.toNetworkType
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.NetworkType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import java.io.File
import java.util.Locale

@ContributesTo(AppScope::class)
@BindingContainer
object JvmEnvironmentBindings {
    @Provides
    @SingleIn(AppScope::class)
    @TelegramDataDirectory
    fun dataDirectory(): String = File(File(appDataDirectory(), "Kotogram"), accountsDirectoryName).absolutePath

    @Provides
    @SingleIn(AppScope::class)
    fun initializationArguments(): InitializationArguments = InitializationArguments.of(
        systemLanguageCode = Locale.getDefault().toLanguageTag(),
        deviceModel = "Desktop",
        systemVersion = "${System.getProperty("os.name")} ${System.getProperty("os.version")}",
        applicationVersion = System.getProperty("jpackage.app-version") ?: "dev",
    )

    @Provides
    fun networkTypes(): Flow<NetworkType> {
        val os = System.getProperty("os.name")
        val arch = System.getProperty("os.arch")
        return when {
            os.startsWith("Mac") && arch == "aarch64" ->
                MacNetworkMonitor().changes().map(MacNetworkKind::toNetworkType)

            os.startsWith("Windows") && arch == "amd64" ->
                WindowsNetworkMonitor().changes().map(WindowsNetworkKind::toNetworkType)

            os.startsWith("Linux") && arch == "amd64" ->
                LinuxNetworkMonitor().changes().map(LinuxNetworkKind::toNetworkType)

            else -> emptyFlow()
        }
    }
}

private fun appDataDirectory(): File {
    val home = System.getProperty("user.home")
    val os = System.getProperty("os.name").lowercase()
    return when {
        "mac" in os -> File(home, "Library/Application Support")
        "win" in os -> File(System.getenv("APPDATA") ?: home)
        else -> File(System.getenv("XDG_DATA_HOME") ?: "$home/.local/share")
    }
}
