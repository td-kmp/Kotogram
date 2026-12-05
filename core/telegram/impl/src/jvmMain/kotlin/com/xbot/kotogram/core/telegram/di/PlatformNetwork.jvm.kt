package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.platform.linux.LinuxNetworkKind
import com.xbot.kotogram.core.platform.linux.LinuxNetworkMonitor
import com.xbot.kotogram.core.platform.macos.MacNetworkKind
import com.xbot.kotogram.core.platform.macos.MacNetworkMonitor
import com.xbot.kotogram.core.platform.windows.WindowsNetworkKind
import com.xbot.kotogram.core.platform.windows.WindowsNetworkMonitor
import com.xbot.kotogram.core.telegram.extensions.toNetworkType
import io.xbot.tdlib.api.NetworkType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koin.core.scope.Scope

internal actual fun Scope.platformNetworkTypes(): Flow<NetworkType>? {
    val os = System.getProperty("os.name")
    val arch = System.getProperty("os.arch")
    return when {
        os.startsWith("Mac") && arch == "aarch64" -> MacNetworkMonitor().changes().map(MacNetworkKind::toNetworkType)

        os.startsWith("Windows") && arch == "amd64" ->
            WindowsNetworkMonitor().changes().map(WindowsNetworkKind::toNetworkType)

        os.startsWith(
            "Linux",
        ) && arch == "amd64" -> LinuxNetworkMonitor().changes().map(LinuxNetworkKind::toNetworkType)

        else -> null
    }
}
