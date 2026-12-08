package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.network.PathNetworkMonitor
import io.xbot.tdlib.api.NetworkType
import kotlinx.coroutines.flow.Flow

internal actual fun platformNetworkTypes(context: PlatformContext): Flow<NetworkType>? =
    PathNetworkMonitor().networkTypes()
