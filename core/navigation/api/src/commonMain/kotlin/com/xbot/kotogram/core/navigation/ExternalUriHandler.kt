package com.xbot.kotogram.core.navigation

import androidx.navigation3.runtime.deeplink.DeepLinkRequest
import androidx.navigation3.runtime.deeplink.DeepLinkUri

// Adapted from AnilibriaRefresh's ExternalUriHandler: a link that comes before the UI waits for its listener.
object ExternalUriHandler {
    private var cached: DeepLinkRequest? = null

    var listener: ((request: DeepLinkRequest) -> Unit)? = null
        set(value) {
            field = value
            if (value != null) {
                cached?.let(value)
                cached = null
            }
        }

    fun onNewUri(request: DeepLinkRequest) {
        val current = listener
        if (current != null) {
            current(request)
            cached = null
        } else {
            cached = request
        }
    }

    fun onNewUri(uri: String) {
        onNewUri(DeepLinkRequest(DeepLinkUri(uri)))
    }
}
