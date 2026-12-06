package com.xbot.kotogram.shared.webproxy

import com.xbot.kotogram.core.telegram.network.WebProxyCarrierEvents
import com.xbot.kotogram.core.telegram.network.WebProxyCarrierHost
import com.xbot.kotogram.core.telegram.network.WebProxyCarrierPage
import io.xbot.tdlib.api.WebProxyCarrier
import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreGraphics.CGRectMake
import platform.UIKit.UIColor
import platform.UIKit.UIView
import platform.UIKit.setAccessibilityElementsHidden
import platform.UIKit.setIsAccessibilityElement
import platform.WebKit.WKWebView
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.ref.WeakReference

// Adapted from Telegram for iOS's WebProxyCarrierWindowHost: off the view hierarchy, WebKit stalls the long poll.
@OptIn(ExperimentalNativeApi::class, ExperimentalForeignApi::class)
class IosWebProxyCarrierHost : WebProxyCarrierHost {
    private var container: WeakReference<UIView>? = null

    fun attachContainer(view: UIView) {
        container = WeakReference(view)
    }

    override suspend fun isSupported(): Boolean = true

    override fun open(
        carrier: WebProxyCarrier,
        events: WebProxyCarrierEvents,
    ): WebProxyCarrierPage = IosWebProxyCarrierPage(carrier, events, this).also { page ->
        dispatch_async(dispatch_get_main_queue()) { page.start() }
    }

    internal fun attachCarrierWebView(webView: WKWebView) {
        val containerView = container?.get() ?: return
        webView.setFrame(CGRectMake(0.0, 0.0, 1.0, 1.0))
        webView.userInteractionEnabled = false
        webView.setIsAccessibilityElement(false)
        webView.setAccessibilityElementsHidden(true)
        webView.allowsLinkPreview = false
        webView.opaque = false
        webView.backgroundColor = UIColor.clearColor
        webView.alpha = CARRIER_ALPHA
        containerView.insertSubview(webView, atIndex = 0)
    }

    internal fun detachCarrierWebView(webView: WKWebView) = webView.removeFromSuperview()
}

// Copied from Telegram for iOS's WebProxyCarrierWindowHost: zero alpha may count as off screen.
private const val CARRIER_ALPHA = 0.01
