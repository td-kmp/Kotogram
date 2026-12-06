package com.xbot.kotogram.core.telegram.network

import io.xbot.tdlib.api.WebProxyCarrier
import io.xbot.tdlib.api.WebProxyCarrierErrorUnsupported

internal object UnsupportedWebProxyCarrierHost : WebProxyCarrierHost {
    override suspend fun isSupported(): Boolean = false

    override fun open(
        carrier: WebProxyCarrier,
        events: WebProxyCarrierEvents,
    ): WebProxyCarrierPage {
        events.onFailure(WebProxyCarrierErrorUnsupported)
        return ClosedPage
    }

    private object ClosedPage : WebProxyCarrierPage {
        override fun deliver(data: ByteArray) = Unit

        override fun close() = Unit
    }
}
