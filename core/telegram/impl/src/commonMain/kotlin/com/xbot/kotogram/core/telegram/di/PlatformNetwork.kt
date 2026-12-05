package com.xbot.kotogram.core.telegram.di

import io.xbot.tdlib.api.NetworkType
import kotlinx.coroutines.flow.Flow
import org.koin.core.scope.Scope

internal expect fun Scope.platformNetworkTypes(): Flow<NetworkType>?
