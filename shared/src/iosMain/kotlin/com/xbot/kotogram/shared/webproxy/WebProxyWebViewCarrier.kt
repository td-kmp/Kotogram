package com.xbot.kotogram.shared.webproxy

import com.xbot.kotogram.core.telegram.network.WebProxyCarrierEvents
import io.xbot.tdlib.api.WebProxyCarrier
import io.xbot.tdlib.api.WebProxyCarrierError
import io.xbot.tdlib.api.WebProxyCarrierErrorLoadFailed
import io.xbot.tdlib.api.WebProxyCarrierErrorTerminated
import io.xbot.tdlib.api.WebProxyCarrierMessageBinary
import io.xbot.tdlib.api.WebProxyCarrierMessageText
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.readValue
import kotlinx.cinterop.usePinned
import platform.CoreGraphics.CGRectZero
import platform.Foundation.NSError
import platform.Foundation.NSHTTPURLResponse
import platform.Foundation.NSNumber
import platform.Foundation.NSURL
import platform.Foundation.NSURLAuthenticationChallenge
import platform.Foundation.NSURLAuthenticationMethodServerTrust
import platform.Foundation.NSURLComponents
import platform.Foundation.NSURLCredential
import platform.Foundation.NSURLRequest
import platform.Foundation.NSURLRequestReloadIgnoringLocalAndRemoteCacheData
import platform.Foundation.NSURLSessionAuthChallengeCancelAuthenticationChallenge
import platform.Foundation.NSURLSessionAuthChallengeDisposition
import platform.Foundation.NSURLSessionAuthChallengePerformDefaultHandling
import platform.Foundation.NSUUID
import platform.Security.SecRandomCopyBytes
import platform.Security.kSecRandomDefault
import platform.WebKit.WKAudiovisualMediaTypeAll
import platform.WebKit.WKContentWorld
import platform.WebKit.WKFrameInfo
import platform.WebKit.WKMediaCaptureType
import platform.WebKit.WKNavigation
import platform.WebKit.WKNavigationAction
import platform.WebKit.WKNavigationActionPolicy
import platform.WebKit.WKNavigationDelegateProtocol
import platform.WebKit.WKNavigationResponse
import platform.WebKit.WKNavigationResponsePolicy
import platform.WebKit.WKPermissionDecision
import platform.WebKit.WKScriptMessage
import platform.WebKit.WKScriptMessageHandlerProtocol
import platform.WebKit.WKSecurityOrigin
import platform.WebKit.WKUIDelegateProtocol
import platform.WebKit.WKUserContentController
import platform.WebKit.WKUserScript
import platform.WebKit.WKUserScriptInjectionTime
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration
import platform.WebKit.WKWebsiteDataStore
import platform.WebKit.WKWindowFeatures
import platform.darwin.DISPATCH_TIME_NOW
import platform.darwin.NSObject
import platform.darwin.dispatch_after
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.darwin.dispatch_time
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.io.encoding.Base64

// Adapted from Telegram for iOS's WebProxyWebViewCarrier, with TDLib's bridge address and framing.
@Suppress("TooManyFunctions")
@OptIn(ExperimentalForeignApi::class, ExperimentalAtomicApi::class)
internal class WebProxyWebViewCarrier(
    private val carrier: WebProxyCarrier,
    private val events: WebProxyCarrierEvents,
    private val host: IosWebProxyCarrierHost,
) : NSObject(),
    WKNavigationDelegateProtocol,
    WKUIDelegateProtocol,
    WKScriptMessageHandlerProtocol {
    private val closed = AtomicBoolean(false)
    private val hostName = carrier.origin.removePrefix(HTTPS_PREFIX)
    private val suffix = NSUUID().UUIDString.replace("-", "")
    private val handlerName = "telegramWebProxy_$suffix"
    private val nonce = randomToken()
    private val pendingSends = ArrayDeque<Delivery>()
    private var webView: WKWebView? = null
    private var initialNavigation = true
    private var evaluatingSend = false
    private var pageSpoke = false

    fun start() {
        val url = NSURL.URLWithString(carrier.url)
        when {
            closed.load() -> Unit
            url == null -> fail(WebProxyCarrierErrorLoadFailed("The bridge's address is invalid"))
            else -> load(url)
        }
    }

    fun send(data: ByteArray) {
        if (closed.load()) return
        dispatch_async(dispatch_get_main_queue()) {
            pendingSends += Delivery(BINARY, Base64.encode(data))
            flushSendQueue()
        }
    }

    fun close() {
        if (!closed.compareAndSet(false, true)) return
        dispatch_async(dispatch_get_main_queue()) {
            if (pageSpoke) {
                pendingSends += Delivery(TEXT, WebProxyBridge.CLOSE_MESSAGE)
                flushSendQueue()
                val after = dispatch_time(DISPATCH_TIME_NOW, WebProxyBridge.CloseDelay.inWholeNanoseconds)
                dispatch_after(after, dispatch_get_main_queue()) { invalidate() }
            } else {
                invalidate()
            }
        }
    }

    private fun load(url: NSURL) {
        val flag = "telegramWebProxyPolicy_$suffix"
        val controller = WKUserContentController()
        controller.addUserScript(userScript(WebProxyHardening.script(hostName, flag), mainFrameOnly = false))
        val bridge = WebProxyBridge.script(carrier.bridgeObjectName, nonce, flag, sendFunction(handlerName))
        controller.addUserScript(userScript(bridge, mainFrameOnly = true))
        if (controller.userScripts.size != SCRIPTS) {
            return fail(WebProxyCarrierErrorLoadFailed("The page's policy couldn't be installed"))
        }
        val view = WKWebView(frame = CGRectZero.readValue(), configuration = configuration(controller))
        controller.addScriptMessageHandler(this, WKContentWorld.pageWorld, handlerName)
        view.navigationDelegate = this
        view.UIDelegate = this
        webView = view
        host.attachCarrierWebView(view)
        view.loadRequest(
            NSURLRequest.requestWithURL(url, NSURLRequestReloadIgnoringLocalAndRemoteCacheData, REQUEST_TIMEOUT),
        )
    }

    private fun flushSendQueue() {
        val view = webView
        val delivery = if (view == null || evaluatingSend) null else pendingSends.removeFirstOrNull()
        if (view == null || delivery == null) return
        evaluatingSend = true
        val body = WebProxyBridge.deliveryBody(carrier.bridgeObjectName)
        val arguments = mapOf<Any?, Any?>("kind" to delivery.kind, "payload" to delivery.payload)
        view.callAsyncJavaScript(body, arguments, null, WKContentWorld.pageWorld) { result, error ->
            evaluatingSend = false
            val accepted = (result as? NSNumber)?.boolValue ?: (result == true)
            if (error == null &&
                accepted
            ) flushSendQueue() else fail(WebProxyCarrierErrorLoadFailed("The bridge didn't take the data"))
        }
    }

    private fun fail(error: WebProxyCarrierError) {
        if (!closed.compareAndSet(false, true)) return
        events.onFailure(error)
        dispatch_async(dispatch_get_main_queue()) { invalidate() }
    }

    private fun invalidate() {
        val view = webView ?: return
        webView = null
        pendingSends.clear()
        view.stopLoading()
        view.navigationDelegate = null
        view.UIDelegate = null
        view.configuration.userContentController.removeScriptMessageHandlerForName(
            handlerName,
            WKContentWorld.pageWorld,
        )
        view.configuration.userContentController.removeAllUserScripts()
        host.detachCarrierWebView(view)
    }

    override fun userContentController(
        userContentController: WKUserContentController,
        didReceiveScriptMessage: WKScriptMessage,
    ) {
        if (closed.load()) return
        val message = didReceiveScriptMessage
        val body = message.body as? Map<*, *>
        val data = body?.get(DATA) as? String
        val fromBridge = message.webView == webView && message.name == handlerName && message.frameInfo.mainFrame &&
            isBridgeOrigin(message.frameInfo.securityOrigin) && isAllowed(webView?.URL) && body?.get(NONCE) == nonce
        when {
            !fromBridge || data == null -> fail(
                WebProxyCarrierErrorLoadFailed("A message came from outside the bridge"),
            )

            body[KIND] == CONTROL -> {
                pageSpoke = true
                events.onMessage(WebProxyCarrierMessageText(data))
            }

            body[KIND] == BINARY -> {
                pageSpoke = true
                events.onMessage(WebProxyCarrierMessageBinary(Base64.decode(data)))
            }

            else -> fail(WebProxyCarrierErrorLoadFailed("The page's policy couldn't be installed"))
        }
    }

    override fun webView(
        webView: WKWebView,
        decidePolicyForNavigationAction: WKNavigationAction,
        decisionHandler: (WKNavigationActionPolicy) -> Unit,
    ) {
        val action = decidePolicyForNavigationAction
        val allowed = !closed.load() && action.targetFrame?.mainFrame == true && !action.shouldPerformDownload &&
            initialNavigation && isAllowed(action.request.URL)
        if (allowed) {
            initialNavigation = false
            decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyAllow)
        } else {
            decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyCancel)
            fail(WebProxyCarrierErrorLoadFailed("The page tried to navigate"))
        }
    }

    override fun webView(
        webView: WKWebView,
        decidePolicyForNavigationResponse: WKNavigationResponse,
        decisionHandler: (WKNavigationResponsePolicy) -> Unit,
    ) {
        val navigation = decidePolicyForNavigationResponse
        val response = navigation.response as? NSHTTPURLResponse
        val allowed = !closed.load() && navigation.forMainFrame && isAllowed(navigation.response.URL) &&
            response?.statusCode == HTTP_OK && response.MIMEType == HTML
        if (allowed) {
            decisionHandler(WKNavigationResponsePolicy.WKNavigationResponsePolicyAllow)
        } else {
            decisionHandler(WKNavigationResponsePolicy.WKNavigationResponsePolicyCancel)
            fail(WebProxyCarrierErrorLoadFailed("HTTP ${response?.statusCode}"))
        }
    }

    @ObjCSignatureOverride
    override fun webView(
        webView: WKWebView,
        didFailNavigation: WKNavigation?,
        withError: NSError,
    ) = fail(WebProxyCarrierErrorLoadFailed("${withError.domain} ${withError.code}"))

    @ObjCSignatureOverride
    override fun webView(
        webView: WKWebView,
        didFailProvisionalNavigation: WKNavigation?,
        withError: NSError,
    ) = fail(WebProxyCarrierErrorLoadFailed("${withError.domain} ${withError.code}"))

    @ObjCSignatureOverride
    override fun webView(
        webView: WKWebView,
        didReceiveServerRedirectForProvisionalNavigation: WKNavigation?,
    ) = fail(WebProxyCarrierErrorLoadFailed("The bridge redirected"))

    override fun webViewWebContentProcessDidTerminate(webView: WKWebView) = fail(WebProxyCarrierErrorTerminated)

    override fun webView(
        webView: WKWebView,
        didReceiveAuthenticationChallenge: NSURLAuthenticationChallenge,
        completionHandler: (NSURLSessionAuthChallengeDisposition, NSURLCredential?) -> Unit,
    ) {
        val method = didReceiveAuthenticationChallenge.protectionSpace.authenticationMethod
        val disposition = if (method == NSURLAuthenticationMethodServerTrust) {
            NSURLSessionAuthChallengePerformDefaultHandling
        } else {
            NSURLSessionAuthChallengeCancelAuthenticationChallenge
        }
        completionHandler(disposition, null)
    }

    override fun webView(
        webView: WKWebView,
        createWebViewWithConfiguration: WKWebViewConfiguration,
        forNavigationAction: WKNavigationAction,
        windowFeatures: WKWindowFeatures,
    ): WKWebView? = null

    override fun webView(
        webView: WKWebView,
        runJavaScriptAlertPanelWithMessage: String,
        initiatedByFrame: WKFrameInfo,
        completionHandler: () -> Unit,
    ) = completionHandler()

    override fun webView(
        webView: WKWebView,
        runJavaScriptConfirmPanelWithMessage: String,
        initiatedByFrame: WKFrameInfo,
        completionHandler: (Boolean) -> Unit,
    ) = completionHandler(false)

    override fun webView(
        webView: WKWebView,
        runJavaScriptTextInputPanelWithPrompt: String,
        defaultText: String?,
        initiatedByFrame: WKFrameInfo,
        completionHandler: (String?) -> Unit,
    ) = completionHandler(null)

    override fun webView(
        webView: WKWebView,
        requestMediaCapturePermissionForOrigin: WKSecurityOrigin,
        initiatedByFrame: WKFrameInfo,
        type: WKMediaCaptureType,
        decisionHandler: (WKPermissionDecision) -> Unit,
    ) = decisionHandler(WKPermissionDecision.WKPermissionDecisionDeny)

    override fun webView(
        webView: WKWebView,
        requestDeviceOrientationAndMotionPermissionForOrigin: WKSecurityOrigin,
        initiatedByFrame: WKFrameInfo,
        decisionHandler: (WKPermissionDecision) -> Unit,
    ) = decisionHandler(WKPermissionDecision.WKPermissionDecisionDeny)

    private fun isAllowed(url: NSURL?): Boolean {
        val port = url?.port?.longValue
        return url != null && url.scheme?.lowercase() == HTTPS && url.host?.lowercase() == hostName &&
            (port == null || port == HTTPS_PORT) &&
            NSURLComponents.componentsWithURL(url, false)?.percentEncodedPath == carrier.pathPrefix
    }

    private fun isBridgeOrigin(origin: WKSecurityOrigin): Boolean =
        origin.protocol == HTTPS && origin.host.lowercase() == hostName &&
            (origin.port == 0L || origin.port == HTTPS_PORT)

    private class Delivery(
        val kind: String,
        val payload: String,
    )
}

private fun configuration(controller: WKUserContentController) = WKWebViewConfiguration().apply {
    userContentController = controller
    websiteDataStore = WKWebsiteDataStore.nonPersistentDataStore()
    preferences.javaScriptCanOpenWindowsAutomatically = false
    preferences.elementFullscreenEnabled = false
    mediaTypesRequiringUserActionForPlayback = WKAudiovisualMediaTypeAll
    allowsAirPlayForMediaPlayback = false
    allowsPictureInPictureMediaPlayback = false
    // Copied from Telegram for iOS: inline, so nothing that plays can take the screen.
    allowsInlineMediaPlayback = true
}

private fun userScript(
    source: String,
    mainFrameOnly: Boolean,
) = WKUserScript(
    source = source,
    injectionTime = WKUserScriptInjectionTime.WKUserScriptInjectionTimeAtDocumentStart,
    forMainFrameOnly = mainFrameOnly,
    inContentWorld = WKContentWorld.pageWorld,
)

private fun sendFunction(handlerName: String): String =
    "(() => { const handler = globalThis.webkit.messageHandlers[${WebProxyHardening.javaScriptString(handlerName)}]; " +
        "return message => handler.postMessage(message); })()"

@OptIn(ExperimentalForeignApi::class)
private fun randomToken(): String {
    val bytes = ByteArray(NONCE_SIZE)
    bytes.usePinned { SecRandomCopyBytes(kSecRandomDefault, NONCE_SIZE.toULong(), it.addressOf(0)) }
    return Base64.UrlSafe.encode(bytes).trimEnd('=')
}

private const val HTTPS = "https"
private const val HTTPS_PREFIX = "https://"
private const val HTTPS_PORT = 443L
private const val HTTP_OK = 200L
private const val HTML = "text/html"
private const val REQUEST_TIMEOUT = 20.0
private const val SCRIPTS = 2
private const val NONCE_SIZE = 32
private const val NONCE = "nonce"
private const val KIND = "kind"
private const val DATA = "data"
private const val CONTROL = "control"
private const val BINARY = "binary"
private const val TEXT = "text"
