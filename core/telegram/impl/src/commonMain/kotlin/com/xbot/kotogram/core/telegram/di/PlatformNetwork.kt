package com.xbot.kotogram.core.telegram.di

import io.xbot.tdlib.api.NetworkType
import kotlinx.coroutines.flow.Flow

internal expect fun platformNetworkTypes(context: PlatformContext): Flow<NetworkType>?
