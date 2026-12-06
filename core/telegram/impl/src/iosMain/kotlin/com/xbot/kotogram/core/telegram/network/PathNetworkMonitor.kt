package com.xbot.kotogram.core.telegram.network

import io.xbot.tdlib.api.NetworkType
import io.xbot.tdlib.api.NetworkTypeMobile
import io.xbot.tdlib.api.NetworkTypeNone
import io.xbot.tdlib.api.NetworkTypeWiFi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import platform.Network.nw_interface_type_cellular
import platform.Network.nw_path_get_status
import platform.Network.nw_path_is_equal
import platform.Network.nw_path_monitor_cancel
import platform.Network.nw_path_monitor_create
import platform.Network.nw_path_monitor_set_queue
import platform.Network.nw_path_monitor_set_update_handler
import platform.Network.nw_path_monitor_start
import platform.Network.nw_path_status_satisfied
import platform.Network.nw_path_t
import platform.Network.nw_path_uses_interface_type
import platform.darwin.dispatch_queue_create

// Adapted from Telegram for iOS's Reachability: satisfied and cellular is mobile, satisfied otherwise Wi-Fi.
internal class PathNetworkMonitor {
    fun networkTypes(): Flow<NetworkType> = callbackFlow {
        val monitor = nw_path_monitor_create()
        var last: nw_path_t = null
        nw_path_monitor_set_update_handler(monitor) { path ->
            if (last == null || !nw_path_is_equal(last, path)) {
                last = path
                trySend(networkTypeOf(path))
            }
        }
        nw_path_monitor_set_queue(monitor, dispatch_queue_create("org.kotogram.network", null))
        nw_path_monitor_start(monitor)
        awaitClose { nw_path_monitor_cancel(monitor) }
    }
}

private fun networkTypeOf(path: nw_path_t): NetworkType = when {
    nw_path_get_status(path) != nw_path_status_satisfied -> NetworkTypeNone
    nw_path_uses_interface_type(path, nw_interface_type_cellular) -> NetworkTypeMobile
    else -> NetworkTypeWiFi
}
