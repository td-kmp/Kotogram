package com.xbot.kotogram.core.telegram

import com.xbot.kotogram.core.telegram.network.WebProxyCarrierHost
import io.xbot.tdlib.api.DeviceToken
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

// Adapted from Telegram for iOS's TelegramApplicationBindings: what the app shell tells core:telegram.
class ApplicationBindings(
    val applicationInForeground: Flow<Boolean>,
    val webProxyCarrierHost: WebProxyCarrierHost? = null,
    val notificationToken: Flow<DeviceToken?> = flowOf(null),
    val isDebuggable: Boolean = false,
)
