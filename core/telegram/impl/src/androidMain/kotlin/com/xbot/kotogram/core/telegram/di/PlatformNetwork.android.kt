package com.xbot.kotogram.core.telegram.di

import android.net.ConnectivityManager
import com.xbot.kotogram.core.telegram.network.ConnectivityNetworkMonitor
import io.xbot.tdlib.api.NetworkType
import kotlinx.coroutines.flow.Flow

internal actual fun platformNetworkTypes(context: PlatformContext): Flow<NetworkType>? =
    context.getSystemService(ConnectivityManager::class.java)?.let {
        ConnectivityNetworkMonitor(it).networkTypes()
    }
