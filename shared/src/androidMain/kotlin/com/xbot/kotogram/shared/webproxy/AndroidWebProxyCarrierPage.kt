package com.xbot.kotogram.shared.webproxy

import android.content.Context
import android.net.Uri
import android.net.http.SslError
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.view.View
import android.webkit.ClientCertRequest
import android.webkit.GeolocationPermissions
import android.webkit.HttpAuthHandler
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.JavaScriptReplyProxy
import androidx.webkit.ProfileStore
import androidx.webkit.ScriptHandler
import androidx.webkit.WebMessageCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.network.WebProxyCarrierEvents
import com.xbot.kotogram.core.telegram.network.WebProxyCarrierPage
import io.xbot.tdlib.api.WebProxyCarrier
import io.xbot.tdlib.api.WebProxyCarrierError
import io.xbot.tdlib.api.WebProxyCarrierErrorLoadFailed
import io.xbot.tdlib.api.WebProxyCarrierErrorTerminated
import io.xbot.tdlib.api.WebProxyCarrierMessageBinary
import io.xbot.tdlib.api.WebProxyCarrierMessageText
import java.io.ByteArrayInputStream
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

internal class AndroidWebProxyCarrierPage(
    private val context: Context,
    private val carrier: WebProxyCarrier,
    private val events: WebProxyCarrierEvents,
) : WebProxyCarrierPage {
    private val main = Handler(Looper.getMainLooper())
    private val closed = AtomicBoolean(false)
    private val host = carrier.origin.removePrefix(HTTPS_PREFIX)
    private var webView: WebView? = null
    private var hardening: ScriptHandler? = null
    private var profile: String? = null
    private var replyProxy: JavaScriptReplyProxy? = null
    private val pending = ArrayDeque<ByteArray>()

    fun start() {
        main.post(::load)
    }

    override fun deliver(data: ByteArray) {
        if (closed.get()) return
        main.post {
            val reply = replyProxy
            if (reply == null) pending += data else reply.postMessage(data)
        }
    }

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        main.post {
            val reply = replyProxy
            if (reply == null) {
                destroy()
            } else {
                reply.postMessage(WebProxyBridge.CLOSE_MESSAGE)
                main.postDelayed(::destroy, WebProxyBridge.CloseDelay.inWholeMilliseconds)
            }
        }
    }

    private fun load() {
        if (closed.get()) return
        if (!carrier.origin.startsWith(
                HTTPS_PREFIX,
            )
        ) return fail(WebProxyCarrierErrorLoadFailed("The origin isn't HTTPS"))
        val view = WebView(context)
        if (WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
            val name = "$PROFILE_PREFIX${UUID.randomUUID()}"
            ProfileStore.getInstance().getOrCreateProfile(name)
            WebViewCompat.setProfile(view, name)
            profile = name
        }
        webView = view
        view.isFocusable = false
        view.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        with(view.settings) {
            javaScriptEnabled = true
            domStorageEnabled = false
            cacheMode = WebSettings.LOAD_NO_CACHE
            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            loadsImagesAutomatically = false
            blockNetworkImage = true
            setGeolocationEnabled(false)
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            mediaPlaybackRequiresUserGesture = true
        }
        val origins = setOf(carrier.origin)
        val flag = "telegramWebProxyPolicy_${UUID.randomUUID().toString().replace("-", "")}"
        hardening = WebViewCompat.addDocumentStartJavaScript(view, WebProxyHardening.script(host, flag), origins)
        WebViewCompat.addWebMessageListener(view, carrier.bridgeObjectName, origins, ::onPostMessage)
        view.webViewClient = Client()
        view.webChromeClient = Chrome
        view.setDownloadListener { _, _, _, _, _ -> }
        view.loadUrl(carrier.url)
    }

    private fun onPostMessage(
        view: WebView,
        message: WebMessageCompat,
        sourceOrigin: Uri,
        isMainFrame: Boolean,
        reply: JavaScriptReplyProxy,
    ) {
        if (closed.get()) return
        if (view !== webView || !isMainFrame || !isBridgeOrigin(sourceOrigin)) {
            return fail(WebProxyCarrierErrorLoadFailed("A message came from outside the bridge"))
        }
        if (replyProxy == null) {
            replyProxy = reply
            while (pending.isNotEmpty()) reply.postMessage(pending.removeFirst())
        }
        when (message.type) {
            WebMessageCompat.TYPE_STRING -> events.onMessage(WebProxyCarrierMessageText(message.data.orEmpty()))
            WebMessageCompat.TYPE_ARRAY_BUFFER -> events.onMessage(WebProxyCarrierMessageBinary(message.arrayBuffer))
        }
    }

    private fun fail(error: WebProxyCarrierError) {
        if (!closed.compareAndSet(false, true)) return
        events.onFailure(error)
        main.post(::destroy)
    }

    private fun destroy() {
        val view = webView ?: return
        webView = null
        replyProxy = null
        pending.clear()
        WebViewCompat.removeWebMessageListener(view, carrier.bridgeObjectName)
        hardening?.remove()
        hardening = null
        view.stopLoading()
        view.destroy()
        val name = profile ?: return
        profile = null
        runCatching { ProfileStore.getInstance().deleteProfile(name) }
            .onFailure { Logger.w(it) { "The web proxy profile is deleted at the next start" } }
    }

    private fun isBridgeOrigin(uri: Uri): Boolean = uri.scheme == HTTPS && uri.host == host && uri.port in HTTPS_PORTS

    private inner class Client : WebViewClient() {
        override fun shouldOverrideUrlLoading(
            view: WebView,
            request: WebResourceRequest,
        ): Boolean {
            if (request.isForMainFrame) fail(WebProxyCarrierErrorLoadFailed("The page tried to navigate"))
            return true
        }

        override fun shouldInterceptRequest(
            view: WebView,
            request: WebResourceRequest,
        ): WebResourceResponse? = if (isBridgeOrigin(request.url)) null else forbidden()

        override fun onReceivedError(
            view: WebView,
            request: WebResourceRequest,
            error: WebResourceError,
        ) {
            if (request.isForMainFrame) fail(WebProxyCarrierErrorLoadFailed(error.description.toString()))
        }

        override fun onReceivedHttpError(
            view: WebView,
            request: WebResourceRequest,
            errorResponse: WebResourceResponse,
        ) {
            if (request.isForMainFrame) fail(WebProxyCarrierErrorLoadFailed("HTTP ${errorResponse.statusCode}"))
        }

        override fun onReceivedSslError(
            view: WebView,
            handler: SslErrorHandler,
            error: SslError,
        ) {
            handler.cancel()
            fail(WebProxyCarrierErrorLoadFailed("TLS error ${error.primaryError}"))
        }

        override fun onReceivedHttpAuthRequest(
            view: WebView,
            handler: HttpAuthHandler,
            host: String?,
            realm: String?,
        ) = handler.cancel()

        override fun onReceivedClientCertRequest(
            view: WebView,
            request: ClientCertRequest,
        ) = request.cancel()

        override fun onRenderProcessGone(
            view: WebView,
            detail: RenderProcessGoneDetail,
        ): Boolean {
            fail(WebProxyCarrierErrorTerminated)
            destroy()
            return true
        }
    }

    private object Chrome : WebChromeClient() {
        override fun onPermissionRequest(request: PermissionRequest) = request.deny()

        override fun onGeolocationPermissionsShowPrompt(
            origin: String,
            callback: GeolocationPermissions.Callback,
        ) = callback.invoke(origin, false, false)

        override fun onShowFileChooser(
            webView: WebView,
            filePathCallback: ValueCallback<Array<Uri>>,
            fileChooserParams: FileChooserParams,
        ): Boolean {
            filePathCallback.onReceiveValue(null)
            return true
        }

        override fun onCreateWindow(
            view: WebView,
            isDialog: Boolean,
            isUserGesture: Boolean,
            resultMsg: Message,
        ): Boolean = false

        override fun onJsAlert(
            view: WebView,
            url: String?,
            message: String?,
            result: JsResult,
        ): Boolean {
            result.cancel()
            return true
        }

        override fun onJsConfirm(
            view: WebView,
            url: String?,
            message: String?,
            result: JsResult,
        ): Boolean {
            result.cancel()
            return true
        }

        override fun onJsPrompt(
            view: WebView,
            url: String?,
            message: String?,
            defaultValue: String?,
            result: JsPromptResult,
        ): Boolean {
            result.cancel()
            return true
        }

        override fun onJsBeforeUnload(
            view: WebView,
            url: String?,
            message: String?,
            result: JsResult,
        ): Boolean {
            result.cancel()
            return true
        }
    }

    private fun forbidden() = WebResourceResponse(
        "text/plain",
        "utf-8",
        FORBIDDEN,
        "Forbidden",
        emptyMap(),
        ByteArrayInputStream(ByteArray(0)),
    )

    companion object {
        const val PROFILE_PREFIX = "kotogram-web-proxy-"
        private const val HTTPS = "https"
        private const val HTTPS_PREFIX = "https://"
        private const val FORBIDDEN = 403
        private val HTTPS_PORTS = setOf(-1, 443)
    }
}
