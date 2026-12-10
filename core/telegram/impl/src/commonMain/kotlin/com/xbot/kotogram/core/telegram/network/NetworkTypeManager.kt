package com.xbot.kotogram.core.telegram.network

import co.touchlab.kermit.Logger
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.NetworkType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.shareIn

// Adapted from TelegramCore's NetworkTypeManagerImpl, without its dedup: TDLib wants every change of the network.
@Inject
@SingleIn(AppScope::class)
class NetworkTypeManager(
    @ForScope(AppScope::class) appScope: CoroutineScope,
    monitor: Flow<NetworkType>,
) {
    val networkType: SharedFlow<NetworkType> = monitor
        .catch { Logger.e(it) { "The network monitor stopped; TDLib keeps the last network type" } }
        .shareIn(appScope, SharingStarted.Eagerly, replay = 1)
}
