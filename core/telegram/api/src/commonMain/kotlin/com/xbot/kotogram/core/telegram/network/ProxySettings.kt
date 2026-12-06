package com.xbot.kotogram.core.telegram.network

import io.xbot.tdlib.api.Proxy
import kotlinx.serialization.Serializable

// Adapted from TelegramCore's ProxySettings, with TDLib's Proxy as the server.
@Serializable
data class ProxySettings(
    val enabled: Boolean = false,
    val servers: List<Proxy> = [],
    val activeServer: Proxy? = null,
    val useForCalls: Boolean = false,
) {
    val effectiveActiveServer: Proxy? get() = if (enabled) activeServer else null
}
