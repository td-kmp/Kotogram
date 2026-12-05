package com.xbot.kotogram.shared.webproxy

import android.content.Context
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewFeature
import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.network.WebProxyCarrierEvents
import com.xbot.kotogram.core.telegram.network.WebProxyCarrierHost
import com.xbot.kotogram.core.telegram.network.WebProxyCarrierPage
import io.xbot.tdlib.api.WebProxyCarrier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Adapted from the relay's ANDROID.md: a private, unattached web view that lives while the app is in the foreground.
class AndroidWebProxyCarrierHost(
    context: Context,
) : WebProxyCarrierHost {
    private val context = context.applicationContext
    private var isSupported: Boolean? = null

    override suspend fun isSupported(): Boolean = withContext(Dispatchers.Main) {
        isSupported ?: RequiredFeatures.all(WebViewFeature::isFeatureSupported).also {
            isSupported = it
            if (it) deleteLeftoverProfiles()
        }
    }

    override fun open(
        carrier: WebProxyCarrier,
        events: WebProxyCarrierEvents,
    ): WebProxyCarrierPage =
        AndroidWebProxyCarrierPage(context, carrier, events).also(AndroidWebProxyCarrierPage::start)

    private fun deleteLeftoverProfiles() {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) return
        val store = ProfileStore.getInstance()
        store.allProfileNames.filter { it.startsWith(AndroidWebProxyCarrierPage.PROFILE_PREFIX) }.forEach { name ->
            runCatching { store.deleteProfile(name) }.onFailure { Logger.w(it) { "A web proxy profile stays" } }
        }
    }
}

private val RequiredFeatures: List<String> = [
    WebViewFeature.WEB_MESSAGE_LISTENER,
    WebViewFeature.WEB_MESSAGE_ARRAY_BUFFER,
    WebViewFeature.DOCUMENT_START_SCRIPT,
]
