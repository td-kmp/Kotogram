package com.xbot.kotogram.shared.webproxy

import com.xbot.kotogram.core.telegram.network.WebProxyCarrierEvents
import com.xbot.kotogram.core.telegram.network.WebProxyCarrierPage
import io.xbot.tdlib.api.WebProxyCarrier

// Workaround: Kotlin/Native can't put a Kotlin interface on an Objective-C subclass, so the page wraps the carrier.
internal class IosWebProxyCarrierPage(
    carrier: WebProxyCarrier,
    events: WebProxyCarrierEvents,
    host: IosWebProxyCarrierHost,
) : WebProxyCarrierPage {
    private val webViewCarrier = WebProxyWebViewCarrier(carrier, events, host)

    fun start() = webViewCarrier.start()

    override fun deliver(data: ByteArray) = webViewCarrier.send(data)

    override fun close() = webViewCarrier.close()
}
