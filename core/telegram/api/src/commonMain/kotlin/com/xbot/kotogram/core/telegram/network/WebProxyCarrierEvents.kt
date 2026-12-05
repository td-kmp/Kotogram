package com.xbot.kotogram.core.telegram.network

import io.xbot.tdlib.api.WebProxyCarrierError
import io.xbot.tdlib.api.WebProxyCarrierMessage

interface WebProxyCarrierEvents {
    fun onMessage(message: WebProxyCarrierMessage)

    fun onFailure(error: WebProxyCarrierError)
}
