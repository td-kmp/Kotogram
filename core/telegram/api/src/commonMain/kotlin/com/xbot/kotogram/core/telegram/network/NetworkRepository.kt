package com.xbot.kotogram.core.telegram.network

import io.xbot.tdlib.api.ConnectionState
import kotlinx.coroutines.flow.StateFlow

interface NetworkRepository {
    val networkState: StateFlow<ConnectionState>
}
