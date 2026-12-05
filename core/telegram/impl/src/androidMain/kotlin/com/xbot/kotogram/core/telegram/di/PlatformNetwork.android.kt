package com.xbot.kotogram.core.telegram.di

import android.net.ConnectivityManager
import com.xbot.kotogram.core.telegram.network.ConnectivityNetworkMonitor
import io.xbot.tdlib.api.NetworkType
import kotlinx.coroutines.flow.Flow
import org.koin.android.ext.koin.androidContext
import org.koin.core.scope.Scope

internal actual fun Scope.platformNetworkTypes(): Flow<NetworkType>? =
    androidContext().getSystemService(ConnectivityManager::class.java)?.let {
        ConnectivityNetworkMonitor(it).networkTypes()
    }
