package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.network.PathNetworkMonitor
import io.xbot.tdlib.api.NetworkType
import kotlinx.coroutines.flow.Flow
import org.koin.core.scope.Scope

internal actual fun Scope.platformNetworkTypes(): Flow<NetworkType>? = PathNetworkMonitor().networkTypes()
