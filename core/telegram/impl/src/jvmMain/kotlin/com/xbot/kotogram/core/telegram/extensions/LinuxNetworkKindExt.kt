package com.xbot.kotogram.core.telegram.extensions

import com.xbot.kotogram.core.platform.linux.LinuxNetworkKind
import io.xbot.tdlib.api.NetworkType
import io.xbot.tdlib.api.NetworkTypeMobile
import io.xbot.tdlib.api.NetworkTypeNone
import io.xbot.tdlib.api.NetworkTypeOther
import io.xbot.tdlib.api.NetworkTypeWiFi

internal fun LinuxNetworkKind.toNetworkType(): NetworkType = when (this) {
    None -> NetworkTypeNone
    WiFi -> NetworkTypeWiFi
    Cellular -> NetworkTypeMobile
    Other -> NetworkTypeOther
}
