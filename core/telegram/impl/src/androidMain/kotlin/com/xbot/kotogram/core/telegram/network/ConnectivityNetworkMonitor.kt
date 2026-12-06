package com.xbot.kotogram.core.telegram.network

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.xbot.kotogram.core.telegram.extensions.toNetworkType
import io.xbot.tdlib.api.NetworkType
import io.xbot.tdlib.api.NetworkTypeNone
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

// Adapted from Telegram for Android's ApplicationLoader, which follows the default network.
internal class ConnectivityNetworkMonitor(
    private val manager: ConnectivityManager,
) {
    fun networkTypes(): Flow<NetworkType> = callbackFlow {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities,
            ) {
                trySend(DefaultNetwork(network.networkHandle, networkCapabilities.toNetworkType()))
            }

            override fun onLost(network: Network) {
                trySend(DefaultNetwork(handle = null, type = NetworkTypeNone))
            }
        }
        if (manager.activeNetwork == null) trySend(DefaultNetwork(handle = null, type = NetworkTypeNone))
        manager.registerDefaultNetworkCallback(callback)
        awaitClose { manager.unregisterNetworkCallback(callback) }
    }.distinctUntilChanged().map { it.type }

    private data class DefaultNetwork(
        val handle: Long?,
        val type: NetworkType,
    )
}
