package com.xbot.kotogram.core.telegram.network

import io.xbot.tdlib.api.NetworkType
import io.xbot.tdlib.api.NetworkTypeNone
import io.xbot.tdlib.api.NetworkTypeOther
import kotlinx.browser.window
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import org.w3c.dom.events.Event

// Adapted from Telegram Web A's useBrowserOnline: the browser tells only online or offline.
internal class BrowserNetworkMonitor {
    fun networkTypes(): Flow<NetworkType> = callbackFlow {
        val online: (Event) -> Unit = { trySend(NetworkTypeOther) }
        val offline: (Event) -> Unit = { trySend(NetworkTypeNone) }
        window.addEventListener(ONLINE, online)
        window.addEventListener(OFFLINE, offline)
        trySend(if (window.navigator.onLine) NetworkTypeOther else NetworkTypeNone)
        awaitClose {
            window.removeEventListener(ONLINE, online)
            window.removeEventListener(OFFLINE, offline)
        }
    }

    private companion object {
        const val ONLINE = "online"
        const val OFFLINE = "offline"
    }
}
