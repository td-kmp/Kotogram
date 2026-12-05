package com.xbot.kotogram.core.telegram

import com.xbot.kotogram.core.telegram.network.WebProxyCarrierHost
import kotlinx.coroutines.flow.Flow

// Adapted from Telegram for iOS's TelegramApplicationBindings: what the app shell tells core:telegram.
class ApplicationBindings(
    val applicationInForeground: Flow<Boolean>,
    val webProxyCarrierHost: WebProxyCarrierHost? = null,
)
