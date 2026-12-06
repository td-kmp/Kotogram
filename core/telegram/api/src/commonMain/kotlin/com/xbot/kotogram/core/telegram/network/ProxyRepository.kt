package com.xbot.kotogram.core.telegram.network

import io.xbot.tdlib.api.Proxy
import kotlinx.coroutines.flow.Flow

interface ProxyRepository {
    val areProxiesSupported: Boolean
    val proxySettings: Flow<ProxySettings>

    suspend fun areWebProxiesSupported(): Boolean

    suspend fun updateProxySettings(transform: (ProxySettings) -> ProxySettings)

    fun serverStatuses(servers: Flow<List<Proxy>>): Flow<Map<Proxy, ProxyServerStatus>>
}
