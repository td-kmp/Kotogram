package com.xbot.kotogram.shared.webproxy

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.xbot.kotogram.core.telegram.network.WebProxyCarrierEvents
import com.xbot.kotogram.core.telegram.network.WebProxyCarrierPage
import com.xbot.kotogram.shared.webproxy.WebProxyHardening.javaScriptString
import dev.nucleusframework.webview.jsbridge.IJsMessageHandler
import dev.nucleusframework.webview.jsbridge.JsMessage
import dev.nucleusframework.webview.jsbridge.WebViewJsBridge
import dev.nucleusframework.webview.request.RequestInterceptor
import dev.nucleusframework.webview.request.WebRequest
import dev.nucleusframework.webview.request.WebRequestInterceptResult
import dev.nucleusframework.webview.web.WebContent
import dev.nucleusframework.webview.web.WebView
import dev.nucleusframework.webview.web.WebViewNavigator
import dev.nucleusframework.webview.web.WebViewState
import io.xbot.tdlib.api.WebProxyCarrier
import io.xbot.tdlib.api.WebProxyCarrierError
import io.xbot.tdlib.api.WebProxyCarrierErrorLoadFailed
import io.xbot.tdlib.api.WebProxyCarrierMessageBinary
import io.xbot.tdlib.api.WebProxyCarrierMessageText
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URI
import java.security.SecureRandom
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.io.encoding.Base64

internal class DesktopWebProxyCarrierPage(
    private val carrier: WebProxyCarrier,
    private val events: WebProxyCarrierEvents,
    private val onGone: (DesktopWebProxyCarrierPage) -> Unit,
) : WebProxyCarrierPage {
    private val closed = AtomicBoolean(false)
    private val failed = AtomicBoolean(false)
    private val host = carrier.origin.removePrefix(HTTPS_PREFIX)
    private val nonce = Base64.UrlSafe.encode(ByteArray(NONCE_SIZE).also(SecureRandom()::nextBytes)).trimEnd('=')
    private val outgoing = Channel<Delivery>(Channel.UNLIMITED)

    @Volatile private var pageSpoke = false

    private val state = WebViewState(WebContent.Url(carrier.url, emptyMap())).apply {
        val flag = "telegramWebProxyPolicy_${UUID.randomUUID().toString().replace("-", "")}"
        webSettings.isJavaScriptEnabled = true
        with(webSettings.desktopWebSettings) {
            initScript = WebProxyHardening.script(host, flag) + "\n" +
                WebProxyBridge.script(carrier.bridgeObjectName, nonce, flag, SEND_FUNCTION)
            incognito = true
            transparent = true
            enableDevtools = false
            enableClipboard = false
            enableNavigationGestures = false
            autoplayWithoutUserInteraction = false
        }
    }

    override fun deliver(data: ByteArray) {
        if (!closed.get()) outgoing.trySend(Delivery(BINARY, Base64.encode(data)))
    }

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        if (pageSpoke && !failed.get()) outgoing.trySend(Delivery(TEXT, WebProxyBridge.CLOSE_MESSAGE))
        outgoing.close()
    }

    @Composable
    fun Content(modifier: Modifier = Modifier) {
        val scope = rememberCoroutineScope()
        val navigator = remember { WebViewNavigator(scope, Interceptor()) }
        val bridge = remember { WebViewJsBridge(navigator, BRIDGE_NAME).apply { register(Handler()) } }
        WebView(state, modifier.size(1.dp), navigator, bridge)
        LaunchedEffect(Unit) {
            for (delivery in outgoing) {
                if (!evaluate(delivery)) fail(WebProxyCarrierErrorLoadFailed("The bridge didn't take the data"))
            }
            if (pageSpoke) delay(WebProxyBridge.CloseDelay)
            onGone(this@DesktopWebProxyCarrierPage)
        }
        LaunchedEffect(Unit) {
            val error = snapshotFlow {
                state.errorsForCurrentRequest.firstOrNull { it.isFromMainFrame }
            }.filterNotNull().first()
            fail(WebProxyCarrierErrorLoadFailed("Error ${error.code}"))
        }
    }

    private suspend fun evaluate(delivery: Delivery): Boolean {
        val webView = snapshotFlow { state.webView }.filterNotNull().first()
        val script = "(() => {\nconst kind = ${javaScriptString(delivery.kind)};\n" +
            "const payload = ${javaScriptString(
                delivery.payload,
            )};\n${WebProxyBridge.deliveryBody(carrier.bridgeObjectName)}\n})()"
        return suspendCancellableCoroutine { continuation ->
            webView.evaluateJavaScript(script) { result -> continuation.resume(result == "true") }
        }
    }

    private fun fail(error: WebProxyCarrierError) {
        if (!failed.compareAndSet(false, true)) return
        if (!closed.get()) events.onFailure(error)
        close()
    }

    private fun isBridgeUrl(url: String): Boolean {
        val uri = runCatching { URI(url) }.getOrNull() ?: return false
        return uri.scheme == HTTPS && uri.host == host && uri.port in HTTPS_PORTS && uri.rawPath == carrier.pathPrefix
    }

    // Workaround: Nucleus's webview asks about the first load twice and calls it a redirect, so only the address decides.
    private inner class Interceptor : RequestInterceptor {
        override fun onInterceptUrlRequest(
            request: WebRequest,
            navigator: WebViewNavigator,
        ): WebRequestInterceptResult {
            if (request.isForMainFrame && isBridgeUrl(request.url)) {
                return WebRequestInterceptResult.Allow
            }
            if (request.isForMainFrame) fail(WebProxyCarrierErrorLoadFailed("The page tried to navigate"))
            return WebRequestInterceptResult.Reject
        }
    }

    private inner class Handler : IJsMessageHandler {
        override fun methodName(): String = METHOD

        override fun handle(
            message: JsMessage,
            navigator: WebViewNavigator?,
            callback: (String) -> Unit,
        ) {
            if (closed.get()) return
            val body = runCatching { Json.parseToJsonElement(message.params).jsonObject }.getOrNull()
            val data = body?.string(DATA)
            if (body?.string(NONCE) != nonce || data == null) {
                return fail(WebProxyCarrierErrorLoadFailed("A message came from outside the bridge"))
            }
            when (body.string(KIND)) {
                CONTROL -> {
                    pageSpoke = true
                    events.onMessage(WebProxyCarrierMessageText(data))
                }

                BINARY -> {
                    pageSpoke = true
                    events.onMessage(WebProxyCarrierMessageBinary(Base64.decode(data)))
                }

                else -> fail(WebProxyCarrierErrorLoadFailed("The page's policy couldn't be installed"))
            }
        }

        private fun JsonObject.string(key: String): String? = runCatching {
            get(key)?.jsonPrimitive?.content
        }.getOrNull()
    }

    private class Delivery(
        val kind: String,
        val payload: String,
    )

    private companion object {
        const val HTTPS = "https"
        const val HTTPS_PREFIX = "https://"
        const val NONCE_SIZE = 32
        const val BRIDGE_NAME = "kotogramCarrier"
        const val METHOD = "telegramWebProxy"
        const val NONCE = "nonce"
        const val KIND = "kind"
        const val DATA = "data"
        const val CONTROL = "control"
        const val BINARY = "binary"
        const val TEXT = "text"
        val HTTPS_PORTS = setOf(-1, 443)

        // Workaround: Nucleus's webview reads the page's messages only as its bridge's JSON, so the bridge speaks it.
        const val SEND_FUNCTION =
            "message => globalThis.ipc.postMessage(JSON.stringify({methodName: '$METHOD', params: message, callbackId: -1}))"
    }
}
