package com.xbot.kotogram.shared.webproxy

import com.xbot.kotogram.core.telegram.network.WebProxyCarrierEvents
import com.xbot.kotogram.core.telegram.network.WebProxyCarrierHost
import com.xbot.kotogram.core.telegram.network.WebProxyCarrierPage
import io.xbot.tdlib.api.WebProxyCarrier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

// Adapted from Telegram Desktop's WebviewCarrier: a web view of its own for every carrier, never shown to the user.
class DesktopWebProxyCarrierHost : WebProxyCarrierHost {
    internal val pages: StateFlow<List<DesktopWebProxyCarrierPage>>
        field = MutableStateFlow<List<DesktopWebProxyCarrierPage>>([])

    override suspend fun isSupported(): Boolean = true

    override fun open(
        carrier: WebProxyCarrier,
        events: WebProxyCarrierEvents,
    ): WebProxyCarrierPage = DesktopWebProxyCarrierPage(carrier, events) { gone -> pages.update { it - gone } }
        .also { page -> pages.update { it + page } }
}
