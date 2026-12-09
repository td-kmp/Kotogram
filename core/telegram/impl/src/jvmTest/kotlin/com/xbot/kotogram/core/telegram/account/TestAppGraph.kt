@file:OptIn(ExperimentalMetroApi::class)

package com.xbot.kotogram.core.telegram.account

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.xbot.kotogram.core.telegram.ApplicationBindings
import com.xbot.kotogram.core.telegram.di.JvmEnvironmentBindings
import com.xbot.kotogram.core.telegram.di.JvmTelegramBindings
import com.xbot.kotogram.core.telegram.di.NonWebTelegramBindings
import com.xbot.kotogram.core.telegram.di.ProxiesSupported
import com.xbot.kotogram.core.telegram.di.SecureStorageLocation
import com.xbot.kotogram.core.telegram.di.StorageBindings
import com.xbot.kotogram.core.telegram.di.TelegramDataDirectory
import com.xbot.kotogram.core.telegram.localization.LocalizationRepository
import com.xbot.kotogram.core.telegram.network.DefaultSharedWakeupManager
import com.xbot.kotogram.core.telegram.network.ProxyRepository
import com.xbot.kotogram.core.telegram.network.SharedWakeupManager
import com.xbot.kotogram.core.telegram.notifications.DeviceTokenRegistration
import com.xbot.kotogram.core.telegram.notifications.InAppNotificationSettingsRepository
import com.xbot.kotogram.core.telegram.notifications.PushNotificationRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.CloseableGraph
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.ExperimentalMetroApi
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.TdLib
import io.xbot.tdlib.api.NetworkType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import okio.FileSystem

@DependencyGraph(
    AppScope::class,
    excludes = [
        JvmEnvironmentBindings::class,
        JvmTelegramBindings::class,
        NonWebTelegramBindings::class,
        StorageBindings::class,
    ],
)
internal interface TestAppGraph : CloseableGraph {
    val accounts: Accounts
    val deviceTokenRegistration: DeviceTokenRegistration
    val registry: DataStore<AccountRecords>
    val sharedWakeupManager: SharedWakeupManager
    val defaultSharedWakeupManager: DefaultSharedWakeupManager
    val proxyRepository: ProxyRepository
    val inAppNotificationSettingsRepository: InAppNotificationSettingsRepository
    val pushNotificationRepository: PushNotificationRepository
    val localizationRepository: LocalizationRepository

    @ForScope(AppScope::class)
    val appScope: CoroutineScope

    @Provides
    fun fileSystem(): FileSystem = FileSystem.SYSTEM

    @Provides
    @SingleIn(AppScope::class)
    fun deviceEncryptionKey(@TelegramDataDirectory root: String): DeviceEncryptionKey =
        FileDeviceEncryptionKey("$root/device.key")

    @Provides
    @ProxiesSupported
    fun proxiesSupported(): Boolean = true

    @Provides
    @SecureStorageLocation
    fun secureStorageLocation(@TelegramDataDirectory root: String): String = "$root/secure_storage"

    @DependencyGraph.Factory
    fun interface Factory {
        @Suppress("LongParameterList")
        fun create(
            @Provides tdLib: TdLib,
            @Provides @TelegramDataDirectory root: String,
            @Provides arguments: InitializationArguments,
            @Provides bindings: ApplicationBindings,
            @Provides networkTypes: Flow<NetworkType>,
            @Provides registry: DataStore<AccountRecords>,
            @Provides preferences: DataStore<Preferences>,
            @Provides cipher: StorageCipher,
            @Provides options: TestOptions,
        ): TestAppGraph
    }
}
