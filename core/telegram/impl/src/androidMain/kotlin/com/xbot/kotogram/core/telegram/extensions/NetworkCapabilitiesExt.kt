package com.xbot.kotogram.core.telegram.extensions

import android.net.NetworkCapabilities
import io.xbot.tdlib.api.NetworkType
import io.xbot.tdlib.api.NetworkTypeMobile
import io.xbot.tdlib.api.NetworkTypeMobileRoaming
import io.xbot.tdlib.api.NetworkTypeOther
import io.xbot.tdlib.api.NetworkTypeWiFi

// Adapted from Telegram X's WatchDog.getConnectionType.
internal fun NetworkCapabilities.toNetworkType(): NetworkType = when {
    hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ->
        NetworkTypeWiFi

    !hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkTypeOther

    hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_ROAMING) -> NetworkTypeMobile

    else -> NetworkTypeMobileRoaming
}
