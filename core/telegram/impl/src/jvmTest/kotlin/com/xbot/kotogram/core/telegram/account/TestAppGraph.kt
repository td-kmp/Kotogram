@file:OptIn(ExperimentalMetroApi::class)

package com.xbot.kotogram.core.telegram.account

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.xbot.kotogram.core.telegram.ApplicationBindings
import com.xbot.kotogram.core.telegram.di.EnvironmentBindings
import com.xbot.kotogram.core.telegram.di.StorageBindings
import com.xbot.kotogram.core.telegram.di.TdLibBindings
import com.xbot.kotogram.core.telegram.di.TelegramDataDirectory
import com.xbot.kotogram.core.telegram.localization.LocalizationRepository
import com.xbot.kotogram.core.telegram.network.DefaultSharedWakeupManager
import com.xbot.kotogram.core.telegram.network.NetworkTypeManager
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

@DependencyGraph(AppScope::class, excludes = [EnvironmentBindings::class, StorageBindings::class, TdLibBindings::class])
internal interface TestAppGraph : CloseableGraph {
    val accounts: SharedAccountContext
    val deviceTokenRegistration: DeviceTokenRegistration
    val accountManager: AccountManager
    val sharedWakeupManager: SharedWakeupManager
    val defaultSharedWakeupManager: DefaultSharedWakeupManager
    val proxyRepository: ProxyRepository
    val inAppNotificationSettingsRepository: InAppNotificationSettingsRepository
    val pushNotificationRepository: PushNotificationRepository
    val localizationRepository: LocalizationRepository

    @ForScope(AppScope::class)
    val appScope: CoroutineScope

    @Provides
    @SingleIn(AppScope::class)
    fun networkTypeManager(
        @ForScope(AppScope::class) appScope: CoroutineScope,
        networkTypes: Flow<NetworkType>,
    ): NetworkTypeManager = NetworkTypeManager(appScope, networkTypes)

    @DependencyGraph.Factory
    fun interface Factory {
        @Suppress("LongParameterList")
        fun create(
            @Provides tdLib: TdLib,
            @Provides @TelegramDataDirectory root: String,
            @Provides arguments: InitializationArguments,
            @Provides bindings: ApplicationBindings,
            @Provides networkTypes: Flow<NetworkType>,
            @Provides accountManager: AccountManager,
            @Provides preferences: DataStore<Preferences>,
            @Provides cipher: StorageCipher,
            @Provides options: TestOptions,
        ): TestAppGraph
    }
}
