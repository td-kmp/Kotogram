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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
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
        deviceModel = deviceModel(),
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

// Adapted from Telegram Desktop's DeviceModelPretty: the Mac's name and chip from system_profiler, "Desktop" elsewhere.
private fun deviceModel(): String =
    if (System.getProperty("os.name").startsWith("Mac")) macModel() ?: "Mac" else "Desktop"

private fun macModel(): String? = runCatching {
    val process = ProcessBuilder("system_profiler", "-json", "SPHardwareDataType", "-detailLevel", "mini")
        .redirectError(ProcessBuilder.Redirect.DISCARD)
        .start()
    val output = process.inputStream.bufferedReader().use { it.readText() }
    val _ = process.waitFor()
    val hardware = Json.parseToJsonElement(
        output,
    ).jsonObject["SPHardwareDataType"]?.jsonArray?.firstOrNull()?.jsonObject
    val name = hardware?.get("machine_name")?.jsonPrimitive?.content.orEmpty()
    val chip = hardware?.get("chip_type")?.jsonPrimitive?.content.orEmpty()
    when {
        name.isEmpty() -> null
        chip.startsWith("Apple ") -> name + chip.removePrefix("Apple")
        else -> name
    }
}.getOrNull()
