package com.xbot.kotogram.core.telegram.network

import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.account.AccountRecordId
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.xbot.tdlib.api.AddProxy
import io.xbot.tdlib.api.DisableProxy
import io.xbot.tdlib.api.GetProxies
import io.xbot.tdlib.api.Proxy
import io.xbot.tdlib.api.RemoveProxy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Adapted from TelegramCore's Account, which follows the app's active proxy, and Telegram X's Tdlib.setProxy.
@Inject
@SingleIn(AccountScope::class)
@ContributesIntoSet(AccountScope::class, binding = binding<ManagedOperation>())
class ManagedProxySettings(
    private val client: AccountClient,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val accountId: AccountRecordId,
    private val repository: DefaultProxyRepository,
) : ManagedOperation {
    override fun start() {
        if (!repository.areProxiesSupported) return
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            repository.current
                .filterNotNull()
                .map { it.effectiveActiveServer }
                .distinctUntilChanged()
                .collect { apply(it) }
        }
    }

    private suspend fun apply(server: Proxy?) {
        val client = client
        if (server == null) {
            client.request(DisableProxy).onLeft {
                Logger.e { "Proxies weren't disabled for ${accountId.value}: $it" }
            }
        } else {
            client.request(AddProxy(proxy = server, enable = true, comment = "")).onLeft {
                Logger.e { "The proxy wasn't enabled for ${accountId.value}: $it" }
            }
        }
        // Adapted from Telegram X's Tdlib.cleanupProxies: only disabled proxies go; a refused one leaves the last on.
        client.request(GetProxies).onRight { added ->
            added.proxies.filterNot { it.isEnabled }.forEach { client.request(RemoveProxy(proxyId = it.id)) }
        }
    }
}
