package com.xbot.kotogram.core.telegram.network

import io.xbot.tdlib.api.WebProxyCarrier

interface WebProxyCarrierHost {
    suspend fun isSupported(): Boolean

    fun open(
        carrier: WebProxyCarrier,
        events: WebProxyCarrierEvents,
    ): WebProxyCarrierPage
}
