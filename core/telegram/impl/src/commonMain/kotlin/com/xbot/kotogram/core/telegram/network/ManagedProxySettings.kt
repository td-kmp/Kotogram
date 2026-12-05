package com.xbot.kotogram.core.telegram.network

import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.account.TdlibInstance
import com.xbot.kotogram.core.telegram.extensions.request
import io.xbot.tdlib.api.AddProxy
import io.xbot.tdlib.api.DisableProxy
import io.xbot.tdlib.api.GetProxies
import io.xbot.tdlib.api.Proxy
import io.xbot.tdlib.api.RemoveProxy
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Adapted from TelegramCore's Account, which follows the app's active proxy, and Telegram X's Tdlib.setProxy.
internal class ManagedProxySettings(
    private val repository: DefaultProxyRepository,
) : ManagedOperation {
    override fun start(instance: TdlibInstance) {
        if (!repository.areProxiesSupported) return
        instance.scope.launch(start = CoroutineStart.UNDISPATCHED) {
            repository.current
                .filterNotNull()
                .map { it.effectiveActiveServer }
                .distinctUntilChanged()
                .collect { apply(instance, it) }
        }
    }

    private suspend fun apply(
        instance: TdlibInstance,
        server: Proxy?,
    ) {
        val client = instance.client
        val kept = if (server == null) {
            client.request(DisableProxy).onLeft {
                Logger.e { "Proxies weren't disabled for ${instance.id.value}: $it" }
            }
            null
        } else {
            client.request(AddProxy(proxy = server, enable = true, comment = ""))
                .onLeft { Logger.e { "The proxy wasn't enabled for ${instance.id.value}: $it" } }
                .getOrNull()
                ?.id
        }
        // Adapted from Telegram X's Tdlib.cleanupProxies: the instance's own list keeps only the active proxy.
        client.request(GetProxies).onRight { added ->
            added.proxies.filter { it.id != kept }.forEach { client.request(RemoveProxy(proxyId = it.id)) }
        }
    }
}
